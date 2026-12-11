import { useEffect, useState, type FormEvent, type ReactNode } from "react";
import { Loader2, Plus, RefreshCw, Send } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, date, percent, titleCase, cx } from "../lib/format";
import { SPENDING_CATEGORIES } from "../lib/options";
import type { Budget, Department, FiscalYear, Revision } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { ProgressBar } from "../components/ProgressBar";
import { Modal } from "../components/Modal";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

export function Budgets() {
  const { hasRole } = useAuth();
  const canEdit = hasRole("FINANCE_ADMIN", "DEPARTMENT_OFFICER");
  const canApprove = hasRole("FINANCE_ADMIN");

  const [fyId, setFyId] = useState<number | null>(null);
  const [selected, setSelected] = useState<Budget | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [createOpen, setCreateOpen] = useState(false);
  const [busy, setBusy] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [revisionTick, setRevisionTick] = useState(0);

  const fiscalYears = useAsync(
    () => api.get<FiscalYear[]>("/fiscal-years").then((r) => r.data),
    []
  );
  const departments = useAsync(
    () => api.get<Department[]>("/departments").then((r) => r.data),
    []
  );

  useEffect(() => {
    if (fyId === null && fiscalYears.data?.length) {
      const open = fiscalYears.data.find((fy) => fy.status === "OPEN") || fiscalYears.data[0];
      setFyId(open.id);
    }
  }, [fiscalYears.data, fyId]);

  const budgets = useAsync(
    () =>
      api
        .get<Budget[]>("/budgets", { params: fyId ? { fiscalYearId: fyId } : {} })
        .then((r) => r.data),
    [fyId],
    fyId !== null
  );

  const revisions = useAsync(
    () =>
      selected
        ? api.get<Revision[]>(`/budgets/${selected.id}/revisions`).then((r) => r.data)
        : Promise.resolve([]),
    [selected?.id, detailOpen, revisionTick],
    Boolean(selected && detailOpen)
  );

  async function refreshSelected(id: number) {
    const response = await api.get<Budget>(`/budgets/${id}`);
    setSelected(response.data);
  }

  async function act(id: number, action: string) {
    setBusy(action);
    setActionError(null);
    try {
      await api.post(`/budgets/${id}/${action}`);
      budgets.reload();
      await refreshSelected(id);
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function createBudget(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy("create");
    setActionError(null);
    try {
      await api.post("/budgets", {
        fiscalYearId: Number(form.get("fiscalYearId")),
        departmentId: Number(form.get("departmentId")),
        title: form.get("title"),
        totalAmount: Number(form.get("totalAmount")),
        notes: form.get("notes") || null,
      });
      setCreateOpen(false);
      budgets.reload();
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function addAllocation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("allocation");
    setActionError(null);
    try {
      await api.post(`/budgets/${selected.id}/allocations`, {
        programName: form.get("programName"),
        category: form.get("category"),
        allocatedAmount: Number(form.get("allocatedAmount")),
        description: form.get("description") || null,
      });
      formEl.reset();
      await refreshSelected(selected.id);
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function requestRevision(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("revision");
    setActionError(null);
    try {
      await api.post(`/budgets/${selected.id}/revisions`, {
        newAmount: Number(form.get("newAmount")),
        reason: form.get("reason"),
      });
      formEl.reset();
      setRevisionTick((value) => value + 1);
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function decideRevision(revisionId: number, approve: boolean) {
    if (!selected) return;
    setBusy(`revision-${revisionId}`);
    setActionError(null);
    try {
      await api.post(`/budgets/${selected.id}/revisions/${revisionId}/decision`, null, {
        params: { approve },
      });
      setRevisionTick((value) => value + 1);
      budgets.reload();
      await refreshSelected(selected.id);
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  function openDetail(budget: Budget) {
    setSelected(budget);
    setDetailOpen(true);
    setActionError(null);
  }

  const rows = budgets.data || [];
  const totals = rows.reduce(
    (acc, row) => ({
      budget: acc.budget + row.totalAmount,
      spent: acc.spent + row.spentAmount,
    }),
    { budget: 0, spent: 0 }
  );

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Budget management"
        title="Departmental budgets"
        subtitle="Prepare, submit, and approve budgets with allocation breakdowns and revision history."
        actions={
          <div className="header-actions">
            <select
              className="input"
              value={fyId ?? ""}
              onChange={(event) => setFyId(Number(event.target.value))}
              aria-label="Fiscal year"
            >
              {(fiscalYears.data || []).map((fy) => (
                <option key={fy.id} value={fy.id}>
                  FY {fy.year} — {titleCase(fy.status)}
                </option>
              ))}
            </select>
            {canEdit && (
              <button type="button" className="btn btn-primary" onClick={() => setCreateOpen(true)}>
                <Plus size={15} /> New budget
              </button>
            )}
          </div>
        }
      />

      <section className="stat-grid stat-grid-3">
        <div className="mini-stat">
          <span>Budgets</span>
          <strong>{rows.length}</strong>
        </div>
        <div className="mini-stat">
          <span>Total budget</span>
          <strong>{currency(totals.budget)}</strong>
        </div>
        <div className="mini-stat">
          <span>Spent to date</span>
          <strong>{currency(totals.spent)}</strong>
        </div>
      </section>

      {budgets.loading && <Loading label="Loading budgets" />}
      {budgets.error && <ErrorState message={budgets.error} onRetry={budgets.reload} />}

      {!budgets.loading && !budgets.error && (
        <Panel
          title="Budget register"
          subtitle="Select a budget to view allocations, revisions, and approvals"
          actions={
            <button type="button" className="btn btn-ghost btn-sm" onClick={budgets.reload}>
              <RefreshCw size={14} /> Refresh
            </button>
          }
          bodyClassName="panel-flush"
        >
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Budget</th>
                  <th>Department</th>
                  <th>Status</th>
                  <th className="num">Total</th>
                  <th className="num">Allocated</th>
                  <th className="num">Spent</th>
                  <th>Utilisation</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {rows.map((budget) => (
                  <tr key={budget.id} className="row-click" onClick={() => openDetail(budget)}>
                    <td>
                      <div className="cell-primary">{budget.title}</div>
                      <div className="cell-sub">v{budget.version} · FY {budget.fiscalYearYear}</div>
                    </td>
                    <td>{budget.departmentName}</td>
                    <td><Badge value={budget.status} /></td>
                    <td className="num">{currency(budget.totalAmount)}</td>
                    <td className="num">{currency(budget.allocatedAmount)}</td>
                    <td className="num">{currency(budget.spentAmount)}</td>
                    <td className="cell-progress">
                      <ProgressBar value={budget.utilizationPercent} showLabel />
                    </td>
                    <td className="cell-action">View →</td>
                  </tr>
                ))}
                {rows.length === 0 && (
                  <tr>
                    <td colSpan={8} className="empty-cell">No budgets for this fiscal year.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </Panel>
      )}

      <Modal
        open={createOpen}
        title="Create budget"
        onClose={() => setCreateOpen(false)}
        footer={
          <button type="submit" form="create-budget" className="btn btn-primary" disabled={busy === "create"}>
            {busy === "create" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Create budget
          </button>
        }
      >
        <form id="create-budget" className="form grid-form" onSubmit={createBudget}>
          <label className="field">
            <span>Fiscal year</span>
            <select name="fiscalYearId" defaultValue={fyId ?? ""} required className="input">
              {(fiscalYears.data || []).map((fy) => (
                <option key={fy.id} value={fy.id}>FY {fy.year} — {titleCase(fy.status)}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Department</span>
            <select name="departmentId" required className="input" defaultValue="">
              <option value="" disabled>Select department</option>
              {(departments.data || []).map((dept) => (
                <option key={dept.id} value={dept.id}>{dept.name} ({dept.code})</option>
              ))}
            </select>
          </label>
          <label className="field field-span">
            <span>Title</span>
            <input name="title" required placeholder="e.g. FY2026 Health Services Budget" />
          </label>
          <label className="field">
            <span>Total amount (USD)</span>
            <input name="totalAmount" type="number" min={0} step="0.01" required />
          </label>
          <label className="field field-span">
            <span>Notes</span>
            <textarea name="notes" rows={3} placeholder="Context or assumptions for this budget" />
          </label>
          {actionError && <div className="form-error field-span">{actionError}</div>}
        </form>
      </Modal>

      <Modal
        open={detailOpen}
        title={selected ? selected.title : "Budget"}
        onClose={() => setDetailOpen(false)}
        wide
        footer={
          selected && canEdit ? (
            <div className="modal-actions">
              {(selected.status === "DRAFT" || selected.status === "REJECTED") && (
                <button type="button" className="btn btn-primary" onClick={() => act(selected.id, "submit")} disabled={busy !== null}>
                  {busy === "submit" ? <Loader2 className="spin" size={15} /> : <Send size={15} />} Submit for approval
                </button>
              )}
              {selected.status === "PENDING_APPROVAL" && canApprove && (
                <>
                  <button type="button" className="btn btn-primary" onClick={() => act(selected.id, "approve")} disabled={busy !== null}>
                    Approve
                  </button>
                  <button type="button" className="btn btn-danger" onClick={() => act(selected.id, "reject")} disabled={busy !== null}>
                    Reject
                  </button>
                </>
              )}
            </div>
          ) : null
        }
      >
        {selected && (
          <div className="stack-sm">
            <div className="detail-grid">
              <Detail label="Department" value={selected.departmentName} />
              <Detail label="Fiscal year" value={`FY ${selected.fiscalYearYear}`} />
              <Detail label="Status" value={<Badge value={selected.status} />} />
              <Detail label="Version" value={`v${selected.version}`} />
              <Detail label="Total" value={currency(selected.totalAmount)} />
              <Detail label="Allocated" value={currency(selected.allocatedAmount)} />
              <Detail label="Spent" value={currency(selected.spentAmount)} />
              <Detail label="Utilisation" value={percent(selected.utilizationPercent)} />
              <Detail label="Created by" value={selected.createdBy} />
              <Detail label="Approved by" value={selected.approvedBy || "—"} />
              <Detail label="Approved at" value={date(selected.approvedAt)} />
              <Detail label="Updated" value={date(selected.updatedAt)} />
            </div>
            {selected.notes && <p className="fine-print">{selected.notes}</p>}
            <ProgressBar value={selected.utilizationPercent} showLabel />

            {actionError && <div className="form-error">{actionError}</div>}

            <h3 className="subsection-title">Allocations</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>Program</th>
                    <th>Category</th>
                    <th className="num">Allocated</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.allocations.length === 0 && (
                    <tr><td colSpan={3} className="empty-cell">No allocations recorded.</td></tr>
                  )}
                  {selected.allocations.map((allocation) => (
                    <tr key={allocation.id}>
                      <td>{allocation.programName}</td>
                      <td>{titleCase(allocation.category)}</td>
                      <td className="num">{currency(allocation.allocatedAmount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {canEdit && (
              <form className="inline-form" onSubmit={addAllocation}>
                <input name="programName" placeholder="Program name" required />
                <select name="category" className="input" defaultValue="OPERATIONS">
                  {SPENDING_CATEGORIES.map((category) => (
                    <option key={category} value={category}>{titleCase(category)}</option>
                  ))}
                </select>
                <input name="allocatedAmount" type="number" min={0} step="0.01" placeholder="Amount" required />
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "allocation"}>
                  Add allocation
                </button>
              </form>
            )}

            <h3 className="subsection-title">Revision requests</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>#</th>
                    <th className="num">Previous</th>
                    <th className="num">New</th>
                    <th>Reason</th>
                    <th>Status</th>
                    <th>Requested</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {revisions.loading && (
                    <tr><td colSpan={7} className="empty-cell">Loading revisions…</td></tr>
                  )}
                  {!revisions.loading && (revisions.data || []).length === 0 && (
                    <tr><td colSpan={7} className="empty-cell">No revision requests.</td></tr>
                  )}
                  {(revisions.data || []).map((revision) => (
                    <tr key={revision.id}>
                      <td>{revision.revisionNumber}</td>
                      <td className="num">{currency(revision.previousAmount)}</td>
                      <td className="num">{currency(revision.newAmount)}</td>
                      <td className="cell-wrap">{revision.reason}</td>
                      <td><Badge value={revision.status} /></td>
                      <td>
                        <div>{dateTimeShort(revision.createdAt)}</div>
                        <div className="cell-sub">{revision.requestedBy}</div>
                      </td>
                      <td>
                        {canApprove && revision.status === "PENDING" && (
                          <div className="row-actions">
                            <button type="button" className="btn btn-ghost btn-xs" onClick={() => decideRevision(revision.id, true)}>
                              Approve
                            </button>
                            <button type="button" className="btn btn-ghost btn-xs" onClick={() => decideRevision(revision.id, false)}>
                              Reject
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {canEdit && (
              <form className="inline-form" onSubmit={requestRevision}>
                <input name="newAmount" type="number" min={0} step="0.01" placeholder="Proposed new total" required />
                <input name="reason" placeholder="Reason for revision" required />
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "revision"}>
                  Request revision
                </button>
              </form>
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

function dateTimeShort(value: string) {
  return new Date(value).toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
}
