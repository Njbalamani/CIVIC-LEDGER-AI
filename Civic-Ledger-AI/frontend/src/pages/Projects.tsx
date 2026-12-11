import { useState, type FormEvent, type ReactNode } from "react";
import { FolderKanban, Loader2, MapPin, Plus, Sparkles, TrendingUp } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, date, percent, titleCase, cx } from "../lib/format";
import { PROJECT_STATUSES } from "../lib/options";
import type { Department, Milestone, Project, ProjectDetail } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Badge } from "../components/Badge";
import { Modal } from "../components/Modal";
import { ProgressBar } from "../components/ProgressBar";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

interface RiskFactor {
  factor: string;
  value: number;
  weight?: number;
  impact?: number;
}

interface RiskResult {
  project_id: number;
  risk_probability: number;
  risk_level: string;
  model_version: string;
  factors: RiskFactor[];
  summary: Record<string, number>;
  explanation: string;
  disclaimer: string;
}

export function Projects() {
  const { hasRole } = useAuth();
  const canEdit = hasRole("FINANCE_ADMIN", "DEPARTMENT_OFFICER");
  const canAssess = hasRole("FINANCE_ADMIN", "AUDITOR", "DEPARTMENT_OFFICER");

  const [statusFilter, setStatusFilter] = useState("ALL");
  const [selected, setSelected] = useState<ProjectDetail | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [risk, setRisk] = useState<RiskResult | null>(null);
  const [riskBusy, setRiskBusy] = useState(false);
  const [modal, setModal] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const projects = useAsync(() => api.get<Project[]>("/projects").then((r) => r.data), []);
  const departments = useAsync(() => api.get<Department[]>("/departments").then((r) => r.data), []);

  const rows = (projects.data || []).filter(
    (project) => statusFilter === "ALL" || project.status === statusFilter
  );

  async function openDetail(id: number) {
    setDetailOpen(true);
    setRisk(null);
    setFormError(null);
    setBusy("detail");
    try {
      const response = await api.get<ProjectDetail>(`/projects/${id}`);
      setSelected(response.data);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function refreshDetail(id: number) {
    const response = await api.get<ProjectDetail>(`/projects/${id}`);
    setSelected(response.data);
    projects.reload();
  }

  async function runRisk() {
    if (!selected) return;
    setRiskBusy(true);
    setFormError(null);
    try {
      const response = await api.post<RiskResult>(`/analytics/project-risk/${selected.project.id}`);
      setRisk(response.data);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setRiskBusy(false);
    }
  }

  async function createProject(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("create");
    setFormError(null);
    try {
      await api.post("/projects", {
        code: form.get("code"),
        name: form.get("name"),
        departmentId: Number(form.get("departmentId")),
        description: form.get("description") || null,
        plannedStart: form.get("plannedStart") || null,
        plannedEnd: form.get("plannedEnd") || null,
        approvedBudget: Number(form.get("approvedBudget")),
        location: form.get("location") || null,
        publicVisible: form.get("publicVisible") === "on",
      });
      formEl.reset();
      setModal(null);
      projects.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function updateProgress(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("progress");
    setFormError(null);
    try {
      await api.patch(`/projects/${selected.project.id}/progress`, {
        progressPercent: Number(form.get("progressPercent")),
        status: form.get("status"),
      });
      formEl.reset();
      await refreshDetail(selected.project.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function addMilestone(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("milestone");
    setFormError(null);
    try {
      await api.post(`/projects/${selected.project.id}/milestones`, {
        title: form.get("title"),
        plannedDate: form.get("plannedDate") || null,
        budgetAmount: form.get("budgetAmount") ? Number(form.get("budgetAmount")) : null,
        notes: form.get("notes") || null,
      });
      formEl.reset();
      await refreshDetail(selected.project.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function completeMilestone(milestone: Milestone) {
    if (!selected) return;
    setBusy(`milestone-${milestone.id}`);
    try {
      await api.post(`/projects/milestones/${milestone.id}/complete`);
      await refreshDetail(selected.project.id);
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Capital delivery"
        title="Public projects"
        subtitle="Monitor delivery against budget and schedule, with explainable overrun risk estimates."
        actions={
          <div className="header-actions">
            <select
              className="input"
              value={statusFilter}
              onChange={(event) => setStatusFilter(event.target.value)}
              aria-label="Filter by status"
            >
              <option value="ALL">All statuses</option>
              {PROJECT_STATUSES.map((status) => (
                <option key={status} value={status}>{titleCase(status)}</option>
              ))}
            </select>
            {canEdit && (
              <button type="button" className="btn btn-primary" onClick={() => { setFormError(null); setModal("create"); }}>
                <Plus size={15} /> New project
              </button>
            )}
          </div>
        }
      />

      {projects.loading && <Loading label="Loading projects" />}
      {projects.error && <ErrorState message={projects.error} onRetry={projects.reload} />}

      {!projects.loading && !projects.error && (
        <div className="project-grid">
          {rows.map((project) => (
            <article key={project.id} className="project-card" onClick={() => openDetail(project.id)}>
              <div className="project-card-head">
                <span className="project-code">{project.code}</span>
                <Badge value={project.status} />
              </div>
              <h3>{project.name}</h3>
              <p className="muted">{project.departmentName}</p>
              <ProgressBar value={project.progressPercent} showLabel />
              <div className="project-figures">
                <div><span>Budget</span><strong>{currency(project.approvedBudget, true)}</strong></div>
                <div><span>Spent</span><strong>{currency(project.currentExpenditure, true)}</strong></div>
                <div>
                  <span>Variance</span>
                  <strong className={project.budgetVariance < 0 ? "text-danger" : "text-positive"}>
                    {currency(project.budgetVariance, true)}
                  </strong>
                </div>
              </div>
              <footer className="project-card-foot">
                <span><MapPin size={13} /> {project.location || "Not specified"}</span>
                <span>{project.publicVisible ? "Public" : "Internal"}</span>
              </footer>
            </article>
          ))}
          {rows.length === 0 && <EmptyState message="No projects match the current filter." />}
        </div>
      )}

      <Modal
        open={modal === "create"}
        title="Create project"
        onClose={() => setModal(null)}
        wide
        footer={
          <button type="submit" form="project-form" className="btn btn-primary" disabled={busy === "create"}>
            {busy === "create" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Create project
          </button>
        }
      >
        <form id="project-form" className="form grid-form" onSubmit={createProject}>
          <label className="field">
            <span>Project code</span>
            <input name="code" required placeholder="PRJ-2026-014" />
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
            <span>Project name</span>
            <input name="name" required />
          </label>
          <label className="field">
            <span>Approved budget</span>
            <input name="approvedBudget" type="number" min={0} step="0.01" required />
          </label>
          <label className="field">
            <span>Location</span>
            <input name="location" placeholder="City / region" />
          </label>
          <label className="field">
            <span>Planned start</span>
            <input name="plannedStart" type="date" />
          </label>
          <label className="field">
            <span>Planned end</span>
            <input name="plannedEnd" type="date" />
          </label>
          <label className="field field-span">
            <span>Description</span>
            <textarea name="description" rows={2} />
          </label>
          <label className="checkbox field-span">
            <input type="checkbox" name="publicVisible" defaultChecked />
            <span>Publish this project on the public portal</span>
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={detailOpen}
        title={selected ? selected.project.name : "Project"}
        onClose={() => { setDetailOpen(false); setSelected(null); setRisk(null); }}
        wide
      >
        {busy === "detail" && <Loading label="Loading project" />}
        {selected && (
          <div className="stack-sm">
            <div className="detail-grid">
              <Detail label="Code" value={selected.project.code} />
              <Detail label="Department" value={selected.project.departmentName} />
              <Detail label="Status" value={<Badge value={selected.project.status} />} />
              <Detail label="Progress" value={percent(selected.project.progressPercent)} />
              <Detail label="Approved budget" value={currency(selected.project.approvedBudget)} />
              <Detail label="Current expenditure" value={currency(selected.project.currentExpenditure)} />
              <Detail label="Variance" value={currency(selected.project.budgetVariance)} />
              <Detail label="Utilisation" value={percent(selected.project.utilizationPercent)} />
              <Detail label="Planned start" value={date(selected.project.plannedStart)} />
              <Detail label="Planned end" value={date(selected.project.plannedEnd)} />
              <Detail label="Location" value={selected.project.location || "—"} />
              <Detail label="Visibility" value={selected.project.publicVisible ? "Public" : "Internal"} />
            </div>
            {selected.project.description && <p className="fine-print">{selected.project.description}</p>}
            <ProgressBar value={selected.project.progressPercent} showLabel />

            {formError && <div className="form-error">{formError}</div>}

            <div className="section-row">
              <h3 className="subsection-title">Overrun risk</h3>
              {canAssess && (
                <button type="button" className="btn btn-ghost btn-sm" onClick={runRisk} disabled={riskBusy}>
                  {riskBusy ? <Loader2 className="spin" size={14} /> : <Sparkles size={14} />}
                  {risk ? "Reassess" : "Assess risk"}
                </button>
              )}
            </div>

            {risk ? (
              <div className="risk-box">
                <div className="risk-head">
                  <div>
                    <span className="muted">Risk probability</span>
                    <strong>{percent(risk.risk_probability * 100)}</strong>
                  </div>
                  <Badge value={risk.risk_level} />
                  <Badge value={risk.model_version} />
                </div>
                <ProgressBar value={risk.risk_probability * 100} />
                <p className="fine-print">{risk.explanation}</p>
                <div className="factor-list">
                  {risk.factors.map((factor) => (
                    <div key={factor.factor} className="factor-row">
                      <span className="factor-name">{factor.factor}</span>
                      <span className="factor-value">{factor.value.toFixed(4)}</span>
                      {factor.weight != null && <span className="factor-tag">weight {factor.weight.toFixed(3)}</span>}
                      {factor.impact != null && <span className="factor-tag">impact {factor.impact.toFixed(4)}</span>}
                    </div>
                  ))}
                </div>
                <p className="fine-print">{risk.disclaimer}</p>
              </div>
            ) : (
              <EmptyState message="No risk assessment generated for this project yet." />
            )}

            {canEdit && (
              <form className="inline-form" onSubmit={updateProgress}>
                <input name="progressPercent" type="number" min={0} max={100} step="0.1" placeholder="Progress %" required />
                <select name="status" className="input" defaultValue={selected.project.status}>
                  {PROJECT_STATUSES.map((status) => (
                    <option key={status} value={status}>{titleCase(status)}</option>
                  ))}
                </select>
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "progress"}>
                  <TrendingUp size={14} /> Update progress
                </button>
              </form>
            )}

            <h3 className="subsection-title">Milestones</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>Milestone</th>
                    <th>Planned</th>
                    <th>Actual</th>
                    <th className="num">Budget</th>
                    <th>Status</th>
                    {canEdit && <th />}
                  </tr>
                </thead>
                <tbody>
                  {selected.milestones.map((milestone) => (
                    <tr key={milestone.id}>
                      <td>{milestone.title}</td>
                      <td>{date(milestone.plannedDate)}</td>
                      <td>{date(milestone.actualDate)}</td>
                      <td className="num">{milestone.budgetAmount != null ? currency(milestone.budgetAmount) : "—"}</td>
                      <td><Badge value={milestone.status} /></td>
                      {canEdit && (
                        <td>
                          {milestone.status !== "COMPLETED" && (
                            <button
                              type="button"
                              className="btn btn-ghost btn-xs"
                              onClick={() => completeMilestone(milestone)}
                              disabled={busy === `milestone-${milestone.id}`}
                            >
                              Complete
                            </button>
                          )}
                        </td>
                      )}
                    </tr>
                  ))}
                  {selected.milestones.length === 0 && (
                    <tr><td colSpan={canEdit ? 6 : 5} className="empty-cell">No milestones recorded.</td></tr>
                  )}
                </tbody>
              </table>
            </div>

            {canEdit && (
              <form className="inline-form" onSubmit={addMilestone}>
                <input name="title" placeholder="Milestone title" required />
                <input name="plannedDate" type="date" />
                <input name="budgetAmount" type="number" min={0} step="0.01" placeholder="Budget" />
                <button type="submit" className="btn btn-ghost btn-sm" disabled={busy === "milestone"}>
                  <Plus size={14} /> Add milestone
                </button>
              </form>
            )}

            <h3 className="subsection-title">Linked expenditures</h3>
            <div className="table-wrap">
              <table className="data-table data-table-compact">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Vendor</th>
                    <th>Category</th>
                    <th className="num">Amount</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.expenditures.map((expenditure) => (
                    <tr key={expenditure.id}>
                      <td>{date(expenditure.expenditureDate)}</td>
                      <td>{expenditure.vendorName || "—"}</td>
                      <td>{titleCase(expenditure.category)}</td>
                      <td className="num">{currency(expenditure.amount)}</td>
                      <td><Badge value={expenditure.status} /></td>
                    </tr>
                  ))}
                  {selected.expenditures.length === 0 && (
                    <tr><td colSpan={5} className="empty-cell">No expenditures linked to this project.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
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
