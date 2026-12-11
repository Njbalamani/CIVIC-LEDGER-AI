import { useState, type FormEvent, type ReactNode } from "react";
import { ClipboardCheck, FilePlus2, Loader2, Lock, Plus } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, date, dateTime, titleCase } from "../lib/format";
import { FINDING_SEVERITIES, FINDING_STATUSES } from "../lib/options";
import type { AuditCase, AuditCaseDetail, Department } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { Modal } from "../components/Modal";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

export function Audit() {
  const { hasRole } = useAuth();
  const canManage = hasRole("FINANCE_ADMIN", "AUDITOR");

  const [detail, setDetail] = useState<AuditCaseDetail | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [modal, setModal] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const cases = useAsync(() => api.get<AuditCase[]>("/audit-cases").then((r) => r.data), []);
  const departments = useAsync(
    () => api.get<Department[]>("/departments").then((r) => r.data),
    [],
    canManage
  );
  const auditLog = useAsync(
    () => api.get("/audit-log").then((r) => r.data as Array<Record<string, unknown>>),
    [],
    canManage
  );

  async function openDetail(id: number) {
    setDetailOpen(true);
    setDetail(null);
    setFormError(null);
    setBusy("detail");
    try {
      const response = await api.get<AuditCaseDetail>(`/audit-cases/${id}`);
      setDetail(response.data);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function refreshDetail(id: number) {
    const response = await api.get<AuditCaseDetail>(`/audit-cases/${id}`);
    setDetail(response.data);
    cases.reload();
  }

  async function createCase(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("case");
    setFormError(null);
    try {
      await api.post("/audit-cases", {
        caseNumber: form.get("caseNumber"),
        title: form.get("title"),
        departmentId: form.get("departmentId") ? Number(form.get("departmentId")) : null,
        leadAuditor: form.get("leadAuditor"),
        openedDate: form.get("openedDate") || null,
        summary: form.get("summary") || null,
      });
      formEl.reset();
      setModal(null);
      cases.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function addFinding(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("finding");
    setFormError(null);
    try {
      await api.post(`/audit-cases/${detail.auditCase.id}/findings`, {
        findingType: form.get("findingType"),
        severity: form.get("severity"),
        description: form.get("description") || null,
        recommendation: form.get("recommendation") || null,
        amountAtRisk: form.get("amountAtRisk") ? Number(form.get("amountAtRisk")) : null,
      });
      formEl.reset();
      await refreshDetail(detail.auditCase.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function updateFindingStatus(findingId: number, status: string) {
    if (!detail) return;
    setBusy(`finding-${findingId}`);
    try {
      await api.patch(`/findings/${findingId}/status`, null, { params: { status } });
      await refreshDetail(detail.auditCase.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function closeCase() {
    if (!detail) return;
    setBusy("close");
    try {
      await api.post(`/audit-cases/${detail.auditCase.id}/close`);
      await refreshDetail(detail.auditCase.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  const rows = cases.data || [];

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Oversight"
        title="Audit & accountability"
        subtitle="Track audit cases, findings, remediation status, and the immutable audit trail."
        actions={
          canManage ? (
            <button type="button" className="btn btn-primary" onClick={() => { setFormError(null); setModal("case"); }}>
              <FilePlus2 size={15} /> New audit case
            </button>
          ) : undefined
        }
      />

      {cases.loading && <Loading label="Loading audit cases" />}
      {cases.error && <ErrorState message={cases.error} onRetry={cases.reload} />}

      {!cases.loading && !cases.error && (
        <Panel title="Audit cases" subtitle={`${rows.length} case(s) under oversight`} bodyClassName="panel-flush">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Case</th>
                  <th>Department</th>
                  <th>Status</th>
                  <th className="num">Findings</th>
                  <th>Lead auditor</th>
                  <th>Opened</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {rows.map((auditCase) => (
                  <tr key={auditCase.id} className="row-click" onClick={() => openDetail(auditCase.id)}>
                    <td>
                      <div className="cell-primary">{auditCase.title}</div>
                      <div className="cell-sub">{auditCase.caseNumber}</div>
                    </td>
                    <td>{auditCase.departmentName || "Cross-department"}</td>
                    <td><Badge value={auditCase.status} /></td>
                    <td className="num">{auditCase.findingCount}</td>
                    <td>{auditCase.leadAuditor}</td>
                    <td>{date(auditCase.openedDate)}</td>
                    <td className="cell-action">Open →</td>
                  </tr>
                ))}
                {rows.length === 0 && (
                  <tr><td colSpan={7} className="empty-cell">No audit cases recorded.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </Panel>
      )}

      {canManage && (
        <Panel
          title="Audit trail"
          subtitle="System-wide activity log for oversight"
          actions={<button type="button" className="btn btn-ghost btn-xs" onClick={auditLog.reload}>Refresh</button>}
          bodyClassName="panel-flush"
        >
          {auditLog.loading && <Loading label="Loading audit trail" />}
          {auditLog.error && <ErrorState message={auditLog.error} onRetry={auditLog.reload} />}
          {auditLog.data && (
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>When</th>
                    <th>Actor</th>
                    <th>Action</th>
                    <th>Entity</th>
                    <th>Details</th>
                  </tr>
                </thead>
                <tbody>
                  {auditLog.data.map((entry, index) => (
                    <tr key={String(entry.id ?? index)}>
                      <td>{dateTime(String(entry.createdAt ?? ""))}</td>
                      <td>{String(entry.actor ?? "—")}</td>
                      <td>{titleCase(String(entry.action ?? ""))}</td>
                      <td className="cell-mono">
                        {String(entry.entityType ?? "")}
                        {entry.entityId ? ` #${String(entry.entityId)}` : ""}
                      </td>
                      <td className="cell-wrap">{String(entry.details ?? "—")}</td>
                    </tr>
                  ))}
                  {auditLog.data.length === 0 && (
                    <tr><td colSpan={5} className="empty-cell">No audit trail entries.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          )}
        </Panel>
      )}

      <Modal
        open={modal === "case"}
        title="Create audit case"
        onClose={() => setModal(null)}
        footer={
          <button type="submit" form="case-form" className="btn btn-primary" disabled={busy === "case"}>
            {busy === "case" ? <Loader2 className="spin" size={15} /> : <ClipboardCheck size={15} />} Create case
          </button>
        }
      >
        <form id="case-form" className="form grid-form" onSubmit={createCase}>
          <label className="field">
            <span>Case number</span>
            <input name="caseNumber" required placeholder="AUD-2026-007" />
          </label>
          <label className="field">
            <span>Department</span>
            <select name="departmentId" className="input" defaultValue="">
              <option value="">Cross-department</option>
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
            <span>Lead auditor</span>
            <input name="leadAuditor" required />
          </label>
          <label className="field">
            <span>Opened date</span>
            <input name="openedDate" type="date" />
          </label>
          <label className="field field-span">
            <span>Summary</span>
            <textarea name="summary" rows={3} />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={detailOpen}
        title={detail ? detail.auditCase.title : "Audit case"}
        onClose={() => { setDetailOpen(false); setDetail(null); }}
        wide
        footer={
          detail && canManage && detail.auditCase.status !== "CLOSED" ? (
            <button type="button" className="btn btn-primary" onClick={closeCase} disabled={busy === "close"}>
              {busy === "close" ? <Loader2 className="spin" size={15} /> : <Lock size={15} />} Close case
            </button>
          ) : null
        }
      >
        {busy === "detail" && <Loading label="Loading case" />}
        {formError && !detail && <div className="form-error">{formError}</div>}
        {detail && (
          <div className="stack-sm">
            <div className="detail-grid">
              <Detail label="Case number" value={detail.auditCase.caseNumber} />
              <Detail label="Department" value={detail.auditCase.departmentName || "Cross-department"} />
              <Detail label="Status" value={<Badge value={detail.auditCase.status} />} />
              <Detail label="Lead auditor" value={detail.auditCase.leadAuditor} />
              <Detail label="Opened" value={date(detail.auditCase.openedDate)} />
              <Detail label="Closed" value={date(detail.auditCase.closedDate)} />
            </div>
            {detail.auditCase.summary && <p className="fine-print">{detail.auditCase.summary}</p>}

            {formError && <div className="form-error">{formError}</div>}

            <h3 className="subsection-title">Findings</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>Type</th>
                    <th>Severity</th>
                    <th>Description</th>
                    <th className="num">Amount at risk</th>
                    <th>Status</th>
                    {canManage && <th>Update</th>}
                  </tr>
                </thead>
                <tbody>
                  {detail.findings.map((finding) => (
                    <tr key={finding.id}>
                      <td>{finding.findingType}</td>
                      <td><Badge value={finding.severity} /></td>
                      <td className="cell-wrap">
                        {finding.description || "—"}
                        {finding.recommendation && (
                          <div className="cell-sub">Rec: {finding.recommendation}</div>
                        )}
                      </td>
                      <td className="num">{finding.amountAtRisk != null ? currency(finding.amountAtRisk) : "—"}</td>
                      <td><Badge value={finding.status} /></td>
                      {canManage && (
                        <td>
                          <select
                            className="input input-sm"
                            value={finding.status}
                            onChange={(event) => updateFindingStatus(finding.id, event.target.value)}
                            aria-label={`Update finding ${finding.id}`}
                          >
                            {FINDING_STATUSES.map((status) => (
                              <option key={status} value={status}>{titleCase(status)}</option>
                            ))}
                          </select>
                        </td>
                      )}
                    </tr>
                  ))}
                  {detail.findings.length === 0 && (
                    <tr><td colSpan={canManage ? 6 : 5} className="empty-cell">No findings recorded.</td></tr>
                  )}
                </tbody>
              </table>
            </div>

            {canManage && (
              <form className="inline-form" onSubmit={addFinding}>
                <input name="findingType" placeholder="Finding type" required />
                <select name="severity" className="input" defaultValue="MEDIUM">
                  {FINDING_SEVERITIES.map((severity) => (
                    <option key={severity} value={severity}>{titleCase(severity)}</option>
                  ))}
                </select>
                <input name="description" placeholder="Description" />
                <input name="amountAtRisk" type="number" min={0} step="0.01" placeholder="Amount at risk" />
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "finding"}>
                  <Plus size={14} /> Add finding
                </button>
              </form>
            )}

            <h3 className="subsection-title">Case history</h3>
            {detail.history.length === 0 ? (
              <EmptyState message="No case-specific history entries." />
            ) : (
              <ul className="timeline">
                {detail.history.map((entry) => (
                  <li key={entry.id}>
                    <div className="timeline-head">
                      <strong>{titleCase(entry.action)}</strong>
                      <span>{entry.actor}</span>
                      <span className="muted">{dateTime(entry.createdAt)}</span>
                    </div>
                    {entry.details && <p>{entry.details}</p>}
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}

function Detail({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="detail-item">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}
