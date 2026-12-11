import { useState, type FormEvent, type ReactNode } from "react";
import { Briefcase, FileSignature, Gavel, Loader2, Plus, Search, ShieldQuestion, Sparkles } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, date, percent, titleCase, cx } from "../lib/format";
import { PROCUREMENT_STATUSES, PROCUREMENT_TYPES, VENDOR_CATEGORIES } from "../lib/options";
import type { Bid, Contract, Department, Procurement, Tender, Vendor } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { Modal } from "../components/Modal";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

type Tab = "procurements" | "tenders" | "contracts" | "vendors";

interface AnalysisFlag {
  flag: string;
  detail: string;
}

interface AnalysisFinding {
  procurement_id: number;
  title: string;
  risk_score: number;
  risk_level: string;
  flags: AnalysisFlag[];
  explanation: string;
}

interface ProcurementAnalysis {
  model_version: string;
  findings: AnalysisFinding[];
  summary: {
    records_analyzed: number;
    flagged: number;
    awarded_total: number;
    estimated_total: number;
    average_bids_per_procurement: number;
  };
  disclaimer: string;
}

const CONTRACT_STATUSES = ["DRAFT", "ACTIVE", "SUSPENDED", "COMPLETED", "TERMINATED"];

export function Procurement() {
  const { hasRole } = useAuth();
  const canEdit = hasRole("FINANCE_ADMIN", "PROCUREMENT_OFFICER");
  const canAnalyze = hasRole("FINANCE_ADMIN", "PROCUREMENT_OFFICER", "AUDITOR");

  const [tab, setTab] = useState<Tab>("procurements");
  const [modal, setModal] = useState<string | null>(null);
  const [selectedTender, setSelectedTender] = useState<Tender | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const [analysis, setAnalysis] = useState<ProcurementAnalysis | null>(null);
  const [analysisBusy, setAnalysisBusy] = useState(false);
  const [analysisError, setAnalysisError] = useState<string | null>(null);

  const departments = useAsync(() => api.get<Department[]>("/departments").then((r) => r.data), []);
  const vendors = useAsync(() => api.get<Vendor[]>("/vendors").then((r) => r.data), []);

  const procurements = useAsync(
    () => api.get<Procurement[]>("/procurements").then((r) => r.data),
    [tab],
    tab === "procurements"
  );
  const tenders = useAsync(
    () => api.get<Tender[]>("/tenders").then((r) => r.data),
    [tab],
    tab === "tenders"
  );
  const contracts = useAsync(
    () => api.get<Contract[]>("/contracts").then((r) => r.data),
    [tab],
    tab === "contracts"
  );

  function openModal(name: string) {
    setFormError(null);
    setModal(name);
  }

  async function submitJson(
    event: FormEvent<HTMLFormElement>,
    path: string,
    key: string,
    transform: (form: FormData) => Record<string, unknown>,
    onDone: () => void
  ) {
    event.preventDefault();
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy(key);
    setFormError(null);
    try {
      await api.post(path, transform(form));
      formEl.reset();
      onDone();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function refreshTender(id: number) {
    const response = await api.get<Tender>(`/tenders/${id}`);
    setSelectedTender(response.data);
    tenders.reload();
  }

  async function evaluateBid(tenderId: number, bidId: number, status: string) {
    setBusy(`bid-${bidId}`);
    try {
      await api.post(`/tenders/${tenderId}/bids/${bidId}/evaluate`, null, { params: { status } });
      await refreshTender(tenderId);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function awardTender(tenderId: number, bidId: number) {
    setBusy(`award-${bidId}`);
    try {
      await api.post(`/tenders/${tenderId}/award`, { bidId });
      await refreshTender(tenderId);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function updateStatus(path: string, status: string) {
    setBusy(`status-${path}`);
    try {
      await api.patch(path, null, { params: { status } });
      procurements.reload();
      contracts.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function toggleVendor(vendor: Vendor) {
    setBusy(`vendor-${vendor.id}`);
    try {
      await api.put(`/vendors/${vendor.id}/qualification`, {
        qualified: !vendor.qualified,
        qualificationNotes: vendor.qualificationNotes,
        riskRating: vendor.riskRating,
      });
      vendors.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function runAnalysis() {
    setAnalysisBusy(true);
    setAnalysisError(null);
    try {
      const response = await api.post<ProcurementAnalysis>("/analytics/procurement-analysis");
      setAnalysis(response.data);
    } catch (error) {
      setAnalysisError(errorMessage(error));
    } finally {
      setAnalysisBusy(false);
    }
  }

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Procurement integrity"
        title="Procurement & contracts"
        subtitle="Manage tenders, evaluate bids, monitor awards, and screen competition patterns."
        actions={
          canEdit ? (
            <div className="header-actions">
              <button type="button" className="btn btn-ghost" onClick={() => openModal("contract")}>
                <FileSignature size={15} /> New contract
              </button>
              <button type="button" className="btn btn-ghost" onClick={() => openModal("procurement")}>
                <Briefcase size={15} /> New procurement
              </button>
              <button type="button" className="btn btn-primary" onClick={() => openModal("tender")}>
                <Plus size={15} /> New tender
              </button>
            </div>
          ) : undefined
        }
      />

      <div className="toolbar">
        <div className="tabs" role="tablist">
          {([
            ["procurements", "Procurements"],
            ["tenders", "Tenders & bids"],
            ["contracts", "Contracts"],
            ["vendors", "Vendors"],
          ] as [Tab, string][]).map(([key, label]) => (
            <button
              key={key}
              type="button"
              role="tab"
              aria-selected={tab === key}
              className={tab === key ? "tab tab-active" : "tab"}
              onClick={() => setTab(key)}
            >
              {label}
            </button>
          ))}
        </div>
        {canAnalyze && (
          <button type="button" className="btn btn-ghost btn-sm" onClick={runAnalysis} disabled={analysisBusy}>
            {analysisBusy ? <Loader2 className="spin" size={14} /> : <Sparkles size={14} />}
            Screen competition signals
          </button>
        )}
      </div>

      {formError && <div className="form-error">{formError}</div>}

      {analysisError && <div className="inline-error">{analysisError}</div>}
      {analysis && (
        <Panel
          title="Procurement signal screening"
          subtitle={`Model ${analysis.model_version} · ${analysis.summary.flagged} of ${analysis.summary.records_analyzed} flagged`}
          actions={<button type="button" className="btn btn-ghost btn-xs" onClick={() => setAnalysis(null)}>Dismiss</button>}
        >
          <div className="analysis-summary">
            <div><span>Estimated total</span><strong>{currency(analysis.summary.estimated_total)}</strong></div>
            <div><span>Awarded total</span><strong>{currency(analysis.summary.awarded_total)}</strong></div>
            <div><span>Avg bids</span><strong>{analysis.summary.average_bids_per_procurement}</strong></div>
          </div>
          {analysis.findings.length === 0 ? (
            <EmptyState message="No procurement competition signals detected in the current dataset." />
          ) : (
            <div className="finding-grid">
              {analysis.findings.map((finding) => (
                <article key={finding.procurement_id} className="finding-card">
                  <div className="finding-head">
                    <strong>{finding.title}</strong>
                    <Badge value={finding.risk_level} />
                  </div>
                  <div className="finding-score">
                    Risk score <strong>{percent(finding.risk_score * 100)}</strong>
                  </div>
                  <ul className="flag-list">
                    {finding.flags.map((flag) => (
                      <li key={flag.flag}>
                        <Badge value={flag.flag} />
                        <span>{flag.detail}</span>
                      </li>
                    ))}
                  </ul>
                  <p className="fine-print">{finding.explanation}</p>
                </article>
              ))}
            </div>
          )}
          <p className="fine-print">{analysis.disclaimer}</p>
        </Panel>
      )}

      {tab === "procurements" && (
        <>
          {procurements.loading && <Loading label="Loading procurements" />}
          {procurements.error && <ErrorState message={procurements.error} onRetry={procurements.reload} />}
          {procurements.data && (
            <Panel title="Procurement register" subtitle="Planned and active sourcing activities" bodyClassName="panel-flush">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Title</th>
                      <th>Department</th>
                      <th>Type</th>
                      <th className="num">Estimated</th>
                      <th className="num">Awarded</th>
                      <th className="num">Bids</th>
                      <th>Status</th>
                      {canEdit && <th>Update</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {procurements.data.map((row) => (
                      <tr key={row.id}>
                        <td>
                          <div className="cell-primary">{row.title}</div>
                          <div className="cell-sub">{row.vendorName || "Vendor not awarded"}</div>
                        </td>
                        <td>{row.departmentName}</td>
                        <td>{titleCase(row.type)}</td>
                        <td className="num">{currency(row.estimatedAmount)}</td>
                        <td className="num">{row.awardedAmount ? currency(row.awardedAmount) : "—"}</td>
                        <td className="num">{row.bidCount}</td>
                        <td><Badge value={row.status} /></td>
                        {canEdit && (
                          <td>
                            <select
                              className="input input-sm"
                              value={row.status}
                              onChange={(event) => updateStatus(`/procurements/${row.id}/status`, event.target.value)}
                              aria-label={`Update status for ${row.title}`}
                            >
                              {PROCUREMENT_STATUSES.map((status) => (
                                <option key={status} value={status}>{titleCase(status)}</option>
                              ))}
                            </select>
                          </td>
                        )}
                      </tr>
                    ))}
                    {procurements.data.length === 0 && (
                      <tr><td colSpan={canEdit ? 8 : 7} className="empty-cell">No procurements recorded.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      {tab === "tenders" && (
        <>
          {tenders.loading && <Loading label="Loading tenders" />}
          {tenders.error && <ErrorState message={tenders.error} onRetry={tenders.reload} />}
          {tenders.data && (
            <Panel title="Tender register" subtitle="Select a tender to review bids and awards" bodyClassName="panel-flush">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Tender</th>
                      <th>Department</th>
                      <th className="num">Estimated</th>
                      <th>Published</th>
                      <th>Closing</th>
                      <th className="num">Bids</th>
                      <th>Status</th>
                      <th />
                    </tr>
                  </thead>
                  <tbody>
                    {tenders.data.map((row) => (
                      <tr key={row.id} className="row-click" onClick={() => { setFormError(null); setSelectedTender(row); }}>
                        <td>
                          <div className="cell-primary">{row.title}</div>
                          <div className="cell-sub">{row.tenderNumber}</div>
                        </td>
                        <td>{row.departmentName}</td>
                        <td className="num">{currency(row.estimatedValue)}</td>
                        <td>{date(row.publishDate)}</td>
                        <td>{date(row.closingDate)}</td>
                        <td className="num">{row.bidCount}</td>
                        <td><Badge value={row.status} /></td>
                        <td className="cell-action">Open →</td>
                      </tr>
                    ))}
                    {tenders.data.length === 0 && (
                      <tr><td colSpan={8} className="empty-cell">No tenders published.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      {tab === "contracts" && (
        <>
          {contracts.loading && <Loading label="Loading contracts" />}
          {contracts.error && <ErrorState message={contracts.error} onRetry={contracts.reload} />}
          {contracts.data && (
            <Panel title="Contract register" subtitle="Awarded agreements and their lifecycle" bodyClassName="panel-flush">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Contract</th>
                      <th>Vendor</th>
                      <th className="num">Value</th>
                      <th>Signed</th>
                      <th>Period</th>
                      <th>Status</th>
                      {canEdit && <th>Update</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {contracts.data.map((row) => (
                      <tr key={row.id}>
                        <td>
                          <div className="cell-primary">{row.contractNumber}</div>
                          <div className="cell-sub">Procurement #{row.procurementId ?? "—"}</div>
                        </td>
                        <td>{row.vendorName}</td>
                        <td className="num">{currency(row.value)}</td>
                        <td>{date(row.signedDate)}</td>
                        <td>{date(row.startDate)} → {date(row.endDate)}</td>
                        <td><Badge value={row.status} /></td>
                        {canEdit && (
                          <td>
                            <select
                              className="input input-sm"
                              value={row.status}
                              onChange={(event) => updateStatus(`/contracts/${row.id}/status`, event.target.value)}
                              aria-label={`Update status for ${row.contractNumber}`}
                            >
                              {CONTRACT_STATUSES.map((status) => (
                                <option key={status} value={status}>{titleCase(status)}</option>
                              ))}
                            </select>
                          </td>
                        )}
                      </tr>
                    ))}
                    {contracts.data.length === 0 && (
                      <tr><td colSpan={canEdit ? 7 : 6} className="empty-cell">No contracts recorded.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      {tab === "vendors" && (
        <>
          <div className="toolbar">
            <span className="muted">{(vendors.data || []).length} registered vendors</span>
            {canEdit && (
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => openModal("vendor")}>
                <Plus size={14} /> Register vendor
              </button>
            )}
          </div>
          {vendors.loading && <Loading label="Loading vendors" />}
          {vendors.error && <ErrorState message={vendors.error} onRetry={vendors.reload} />}
          {vendors.data && (
            <Panel title="Vendor directory" subtitle="Qualification status and risk rating" bodyClassName="panel-flush">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Vendor</th>
                      <th>Category</th>
                      <th>Registration</th>
                      <th>Contact</th>
                      <th>Qualified</th>
                      <th>Risk</th>
                      {canEdit && <th />}
                    </tr>
                  </thead>
                  <tbody>
                    {vendors.data.map((vendor) => (
                      <tr key={vendor.id}>
                        <td><div className="cell-primary">{vendor.name}</div></td>
                        <td>{titleCase(vendor.category)}</td>
                        <td className="cell-mono">{vendor.registrationNumber}</td>
                        <td>{vendor.contactEmail || "—"}</td>
                        <td><Badge value={vendor.qualified ? "QUALIFIED" : "PENDING"} /></td>
                        <td>{vendor.riskRating ? <Badge value={vendor.riskRating} /> : "—"}</td>
                        {canEdit && (
                          <td>
                            <button
                              type="button"
                              className="btn btn-ghost btn-xs"
                              onClick={() => toggleVendor(vendor)}
                              disabled={busy === `vendor-${vendor.id}`}
                            >
                              {vendor.qualified ? "Suspend" : "Qualify"}
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                    {vendors.data.length === 0 && (
                      <tr><td colSpan={canEdit ? 7 : 6} className="empty-cell">No vendors registered.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      <Modal
        open={modal === "procurement"}
        title="Create procurement"
        onClose={() => setModal(null)}
        footer={
          <button type="submit" form="procurement-form" className="btn btn-primary" disabled={busy === "procurement"}>
            {busy === "procurement" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Create procurement
          </button>
        }
      >
        <form
          id="procurement-form"
          className="form grid-form"
          onSubmit={(event) =>
            submitJson(
              event,
              "/procurements",
              "procurement",
              (form) => ({
                title: form.get("title"),
                departmentId: Number(form.get("departmentId")),
                type: form.get("type"),
                estimatedAmount: Number(form.get("estimatedAmount")),
                startDate: form.get("startDate") || null,
                endDate: form.get("endDate") || null,
                description: form.get("description") || null,
              }),
              () => { setModal(null); procurements.reload(); }
            )
          }
        >
          <label className="field field-span">
            <span>Title</span>
            <input name="title" required placeholder="e.g. Regional hospital equipment" />
          </label>
          <label className="field">
            <span>Department</span>
            <select name="departmentId" className="input" required defaultValue="">
              <option value="" disabled>Select department</option>
              {(departments.data || []).map((dept) => (
                <option key={dept.id} value={dept.id}>{dept.name}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Type</span>
            <select name="type" className="input" defaultValue="OPEN_TENDER">
              {PROCUREMENT_TYPES.map((type) => (
                <option key={type} value={type}>{titleCase(type)}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Estimated amount</span>
            <input name="estimatedAmount" type="number" min={0.01} step="0.01" required />
          </label>
          <label className="field">
            <span>Start date</span>
            <input name="startDate" type="date" />
          </label>
          <label className="field">
            <span>End date</span>
            <input name="endDate" type="date" />
          </label>
          <label className="field field-span">
            <span>Description</span>
            <textarea name="description" rows={2} />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={modal === "tender"}
        title="Create tender"
        onClose={() => setModal(null)}
        footer={
          <button type="submit" form="tender-form" className="btn btn-primary" disabled={busy === "tender"}>
            {busy === "tender" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Create tender
          </button>
        }
      >
        <form
          id="tender-form"
          className="form grid-form"
          onSubmit={(event) =>
            submitJson(
              event,
              "/tenders",
              "tender",
              (form) => ({
                tenderNumber: form.get("tenderNumber"),
                title: form.get("title"),
                description: form.get("description") || null,
                departmentId: Number(form.get("departmentId")),
                procurementId: form.get("procurementId") ? Number(form.get("procurementId")) : null,
                estimatedValue: Number(form.get("estimatedValue")),
                publishDate: form.get("publishDate") || null,
                closingDate: form.get("closingDate") || null,
              }),
              () => { setModal(null); tenders.reload(); }
            )
          }
        >
          <label className="field">
            <span>Tender number</span>
            <input name="tenderNumber" required placeholder="TND-2026-014" />
          </label>
          <label className="field">
            <span>Department</span>
            <select name="departmentId" className="input" required defaultValue="">
              <option value="" disabled>Select department</option>
              {(departments.data || []).map((dept) => (
                <option key={dept.id} value={dept.id}>{dept.name}</option>
              ))}
            </select>
          </label>
          <label className="field field-span">
            <span>Title</span>
            <input name="title" required />
          </label>
          <label className="field">
            <span>Estimated value</span>
            <input name="estimatedValue" type="number" min={0.01} step="0.01" required />
          </label>
          <label className="field">
            <span>Publish date</span>
            <input name="publishDate" type="date" />
          </label>
          <label className="field">
            <span>Closing date</span>
            <input name="closingDate" type="date" />
          </label>
          <label className="field field-span">
            <span>Description</span>
            <textarea name="description" rows={2} />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={modal === "contract"}
        title="Create contract"
        onClose={() => setModal(null)}
        footer={
          <button type="submit" form="contract-form" className="btn btn-primary" disabled={busy === "contract"}>
            {busy === "contract" ? <Loader2 className="spin" size={15} /> : <FileSignature size={15} />} Create contract
          </button>
        }
      >
        <form
          id="contract-form"
          className="form grid-form"
          onSubmit={(event) =>
            submitJson(
              event,
              "/contracts",
              "contract",
              (form) => ({
                contractNumber: form.get("contractNumber"),
                vendorId: Number(form.get("vendorId")),
                value: Number(form.get("value")),
                signedDate: form.get("signedDate") || null,
                startDate: form.get("startDate") || null,
                endDate: form.get("endDate") || null,
              }),
              () => { setModal(null); contracts.reload(); }
            )
          }
        >
          <label className="field">
            <span>Contract number</span>
            <input name="contractNumber" required placeholder="CTR-2026-011" />
          </label>
          <label className="field">
            <span>Vendor</span>
            <select name="vendorId" className="input" required defaultValue="">
              <option value="" disabled>Select vendor</option>
              {(vendors.data || []).map((vendor) => (
                <option key={vendor.id} value={vendor.id}>{vendor.name}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Value</span>
            <input name="value" type="number" min={0.01} step="0.01" required />
          </label>
          <label className="field">
            <span>Signed date</span>
            <input name="signedDate" type="date" />
          </label>
          <label className="field">
            <span>Start date</span>
            <input name="startDate" type="date" />
          </label>
          <label className="field">
            <span>End date</span>
            <input name="endDate" type="date" />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={modal === "vendor"}
        title="Register vendor"
        onClose={() => setModal(null)}
        footer={
          <button type="submit" form="vendor-form" className="btn btn-primary" disabled={busy === "vendor"}>
            {busy === "vendor" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Register
          </button>
        }
      >
        <form
          id="vendor-form"
          className="form grid-form"
          onSubmit={(event) =>
            submitJson(
              event,
              "/vendors",
              "vendor",
              (form) => ({
                name: form.get("name"),
                registrationNumber: form.get("registrationNumber"),
                taxId: form.get("taxId") || null,
                category: form.get("category"),
                contactEmail: form.get("contactEmail") || null,
                phone: form.get("phone") || null,
                address: form.get("address") || null,
                qualified: false,
                qualificationNotes: null,
              }),
              () => { setModal(null); vendors.reload(); }
            )
          }
        >
          <label className="field field-span">
            <span>Vendor name</span>
            <input name="name" required />
          </label>
          <label className="field">
            <span>Registration number</span>
            <input name="registrationNumber" required />
          </label>
          <label className="field">
            <span>Tax ID</span>
            <input name="taxId" />
          </label>
          <label className="field">
            <span>Category</span>
            <select name="category" className="input" defaultValue="GOODS">
              {VENDOR_CATEGORIES.map((category) => (
                <option key={category} value={category}>{titleCase(category)}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Contact email</span>
            <input name="contactEmail" type="email" />
          </label>
          <label className="field">
            <span>Phone</span>
            <input name="phone" />
          </label>
          <label className="field field-span">
            <span>Address</span>
            <input name="address" />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={Boolean(selectedTender)}
        title={selectedTender ? `${selectedTender.tenderNumber} — ${selectedTender.title}` : "Tender"}
        onClose={() => setSelectedTender(null)}
        wide
      >
        {selectedTender && (
          <div className="stack-sm">
            <div className="detail-grid">
              <DetailItem label="Department" value={selectedTender.departmentName} />
              <DetailItem label="Status" value={<Badge value={selectedTender.status} />} />
              <DetailItem label="Estimated value" value={currency(selectedTender.estimatedValue)} />
              <DetailItem label="Bids received" value={String(selectedTender.bidCount)} />
              <DetailItem label="Published" value={date(selectedTender.publishDate)} />
              <DetailItem label="Closing" value={date(selectedTender.closingDate)} />
            </div>
            {selectedTender.description && <p className="fine-print">{selectedTender.description}</p>}

            <h3 className="subsection-title">Bids</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>Vendor</th>
                    <th className="num">Amount</th>
                    <th>Submitted</th>
                    <th>Status</th>
                    <th>Scores</th>
                    {canEdit && <th />}
                  </tr>
                </thead>
                <tbody>
                  {selectedTender.bids.map((bid) => (
                    <tr key={bid.id}>
                      <td>{bid.vendorName}</td>
                      <td className="num">{currency(bid.amount)}</td>
                      <td>{date(bid.submittedAt)}</td>
                      <td><Badge value={bid.status} /></td>
                      <td>
                        {bid.technicalScore != null || bid.financialScore != null
                          ? `${bid.technicalScore ?? "—"} / ${bid.financialScore ?? "—"}`
                          : "—"}
                      </td>
                      {canEdit && (
                        <td>
                          <div className="row-actions">
                            {bid.status !== "AWARDED" && bid.status !== "DISQUALIFIED" && (
                              <>
                                <button
                                  type="button"
                                  className="btn btn-ghost btn-xs"
                                  onClick={() => evaluateBid(selectedTender.id, bid.id, "TECHNICALLY_QUALIFIED")}
                                  disabled={busy === `bid-${bid.id}`}
                                >
                                  Qualify
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-ghost btn-xs"
                                  onClick={() => evaluateBid(selectedTender.id, bid.id, "DISQUALIFIED")}
                                  disabled={busy === `bid-${bid.id}`}
                                >
                                  Disqualify
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-primary btn-xs"
                                  onClick={() => awardTender(selectedTender.id, bid.id)}
                                  disabled={busy === `award-${bid.id}`}
                                >
                                  <Gavel size={13} /> Award
                                </button>
                              </>
                            )}
                            {bid.status === "AWARDED" && <span className="muted">Awarded</span>}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                  {selectedTender.bids.length === 0 && (
                    <tr><td colSpan={canEdit ? 6 : 5} className="empty-cell">No bids submitted.</td></tr>
                  )}
                </tbody>
              </table>
            </div>

            {formError && <div className="form-error">{formError}</div>}

            {canEdit && (
              <form
                className="inline-form"
                onSubmit={(event) =>
                  submitJson(
                    event,
                    `/tenders/${selectedTender.id}/bids`,
                    "bid",
                    (form) => ({
                      vendorId: Number(form.get("vendorId")),
                      amount: Number(form.get("amount")),
                      comments: form.get("comments") || null,
                    }),
                    async () => { await refreshTender(selectedTender.id); }
                  )
                }
              >
                <select name="vendorId" className="input" required defaultValue="">
                  <option value="" disabled>Select vendor</option>
                  {(vendors.data || []).map((vendor) => (
                    <option key={vendor.id} value={vendor.id}>{vendor.name}</option>
                  ))}
                </select>
                <input name="amount" type="number" min={0.01} step="0.01" placeholder="Bid amount" required />
                <input name="comments" placeholder="Comments" />
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "bid"}>
                  {busy === "bid" ? <Loader2 className="spin" size={14} /> : <Plus size={14} />} Add bid
                </button>
              </form>
            )}

            {selectedTender.bids.length === 1 && (
              <div className="callout callout-warning">
                <ShieldQuestion size={16} />
                <span>Single-bid tenders are screened as a competition signal. Review the justification before award.</span>
              </div>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}

function DetailItem({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="detail-item">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}
