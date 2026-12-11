import { useEffect, useState, type FormEvent, type ReactNode } from "react";
import { AlertTriangle, Info, Loader2, ScanSearch, ShieldAlert } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, dateTime, percent, titleCase, cx } from "../lib/format";
import { REVIEW_DECISIONS } from "../lib/options";
import type {
  Alert,
  AlertDetail,
  DetectionResult,
  FiscalYear,
  ModelInfo,
} from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { Modal } from "../components/Modal";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

const STATUS_FILTERS = ["ALL", "OPEN", "UNDER_REVIEW", "CONFIRMED", "DISMISSED", "RESOLVED"];

export function Anomalies() {
  const { hasRole } = useAuth();
  const canDetect = hasRole("FINANCE_ADMIN", "AUDITOR");
  const canReview = hasRole("FINANCE_ADMIN", "AUDITOR", "PROCUREMENT_OFFICER");

  const [statusFilter, setStatusFilter] = useState("ALL");
  const [year, setYear] = useState<number | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<AlertDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [busy, setBusy] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [detection, setDetection] = useState<DetectionResult | null>(null);

  const fiscalYears = useAsync(() => api.get<FiscalYear[]>("/fiscal-years").then((r) => r.data), []);

  useEffect(() => {
    if (year === null && fiscalYears.data?.length) {
      const open = fiscalYears.data.find((fy) => fy.status === "OPEN") || fiscalYears.data[0];
      setYear(open.year);
    }
  }, [fiscalYears.data, year]);

  const alerts = useAsync(
    () =>
      api
        .get<Alert[]>("/anomalies", {
          params: statusFilter === "ALL" ? {} : { status: statusFilter },
        })
        .then((r) => r.data),
    [statusFilter]
  );

  const models = useAsync(() => api.get<ModelInfo[]>("/anomalies/models").then((r) => r.data), []);

  async function openDetail(id: number) {
    setDetailOpen(true);
    setDetailLoading(true);
    setActionError(null);
    try {
      const response = await api.get<AlertDetail>(`/anomalies/${id}`);
      setDetail(response.data);
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setDetailLoading(false);
    }
  }

  async function runDetection() {
    setBusy("detect");
    setActionError(null);
    try {
      const response = await api.post<DetectionResult>("/anomalies/detect", null, {
        params: year ? { year } : {},
      });
      setDetection(response.data);
      alerts.reload();
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function review(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail) return;
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("review");
    setActionError(null);
    try {
      const response = await api.post<AlertDetail>(`/anomalies/${detail.alert.id}/review`, {
        decision: form.get("decision"),
        comments: form.get("comments") || null,
      });
      setDetail(response.data);
      formEl.reset();
      alerts.reload();
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  const rows = alerts.data || [];

  return (
    <div className="stack">
      <PageHeader
        eyebrow="AI oversight"
        title="Anomaly review center"
        subtitle="Explainable spending, duplicate, and competition signals for human review — never automatic findings."
        actions={
          <div className="header-actions">
            <select className="input" value={year ?? ""} onChange={(e) => setYear(Number(e.target.value))} aria-label="Fiscal year">
              {(fiscalYears.data || []).map((fy) => (
                <option key={fy.id} value={fy.year}>FY {fy.year}</option>
              ))}
            </select>
            {canDetect && (
              <button type="button" className="btn btn-primary" onClick={runDetection} disabled={busy === "detect"}>
                {busy === "detect" ? <Loader2 className="spin" size={15} /> : <ScanSearch size={15} />}
                Run detection
              </button>
            )}
          </div>
        }
      />

      <div className="callout callout-warning">
        <ShieldAlert size={16} />
        <span>
          Alerts are statistical or rule-based review signals derived from synthetic demo data. They do not
          establish wrongdoing and must be validated by an authorised reviewer.
        </span>
      </div>

      {actionError && <div className="form-error">{actionError}</div>}

      {detection && (
        <Panel
          title="Detection run complete"
          subtitle={`${detection.created} created · ${detection.skipped} deduplicated · ${detection.modelVersion}`}
          actions={<button type="button" className="btn btn-ghost btn-xs" onClick={() => setDetection(null)}>Dismiss</button>}
        >
          <p className="fine-print">{detection.note}</p>
        </Panel>
      )}

      <div className="toolbar">
        <div className="chip-row" role="group" aria-label="Filter by status">
          {STATUS_FILTERS.map((status) => (
            <button
              key={status}
              type="button"
              className={cx("chip", statusFilter === status && "chip-active")}
              onClick={() => setStatusFilter(status)}
            >
              {status === "ALL" ? "All alerts" : titleCase(status)}
            </button>
          ))}
        </div>
        <span className="muted">{rows.length} alert(s)</span>
      </div>

      {alerts.loading && <Loading label="Loading alerts" />}
      {alerts.error && <ErrorState message={alerts.error} onRetry={alerts.reload} />}

      {!alerts.loading && !alerts.error && (
        <Panel title="Alert queue" subtitle="Ordered by model score and detection time" bodyClassName="panel-flush">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Severity</th>
                  <th>Type</th>
                  <th>Context</th>
                  <th className="num">Score</th>
                  <th>Status</th>
                  <th>Detected</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {rows.map((alert) => (
                  <tr key={alert.id} className="row-click" onClick={() => openDetail(alert.id)}>
                    <td><Badge value={alert.severity} /></td>
                    <td>{titleCase(alert.alertType)}</td>
                    <td>
                      <div className="cell-primary">{alert.vendorName || alert.projectName || "System-wide"}</div>
                      <div className="cell-sub">
                        {alert.expenditureId ? `Expenditure #${alert.expenditureId}` : "Aggregate signal"}
                      </div>
                    </td>
                    <td className="num">{percent(alert.score * 100)}</td>
                    <td><Badge value={alert.status} /></td>
                    <td>{dateTime(alert.detectedAt)}</td>
                    <td className="cell-action">Review →</td>
                  </tr>
                ))}
                {rows.length === 0 && (
                  <tr>
                    <td colSpan={7} className="empty-cell">
                      No alerts for this filter. {canDetect ? "Run detection to analyse FY " + year + "." : ""}
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </Panel>
      )}

      <Panel
        title="Model registry"
        subtitle="Versions, training references, and evaluation provenance"
        actions={<button type="button" className="btn btn-ghost btn-xs" onClick={models.reload}>Refresh</button>}
        bodyClassName="panel-flush"
      >
        {models.loading && <Loading label="Loading model registry" />}
        {models.error && <ErrorState message={models.error} onRetry={models.reload} />}
        {models.data && (
          <div className="table-wrap">
            <table className="data-table data-table-compact">
              <thead>
                <tr>
                  <th>Model</th>
                  <th>Version</th>
                  <th>Status</th>
                  <th>Trained</th>
                  <th>Dataset</th>
                  <th>Description</th>
                </tr>
              </thead>
              <tbody>
                {models.data.map((model) => (
                  <tr key={`${model.modelName}-${model.modelVersion}`}>
                    <td className="cell-mono">{model.modelName}</td>
                    <td className="cell-mono">{model.modelVersion}</td>
                    <td><Badge value={model.status} /></td>
                    <td>{model.trainedAt}</td>
                    <td className="cell-wrap">{model.datasetReference}</td>
                    <td className="cell-wrap">{model.description}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Panel>

      <Modal
        open={detailOpen}
        title={detail ? titleCase(detail.alert.alertType) : "Alert detail"}
        onClose={() => { setDetailOpen(false); setDetail(null); }}
        wide
      >
        {detailLoading && <Loading label="Loading alert" />}
        {!detailLoading && !detail && actionError && <div className="form-error">{actionError}</div>}
        {detail && (
          <div className="stack-sm">
            <div className="detail-grid">
              <DetailItem label="Severity" value={<Badge value={detail.alert.severity} />} />
              <DetailItem label="Status" value={<Badge value={detail.alert.status} />} />
              <DetailItem label="Score" value={percent(detail.alert.score * 100)} />
              <DetailItem label="Model" value={<span className="cell-mono">{detail.alert.modelVersion}</span>} />
              <DetailItem label="Detected" value={dateTime(detail.alert.detectedAt)} />
              <DetailItem label="Reviewed by" value={detail.alert.reviewedBy || "—"} />
            </div>

            {detail.alert.vendorName && (
              <div className="inline-fact">
                <span>Vendor</span>
                <strong>{detail.alert.vendorName}</strong>
              </div>
            )}

            <div className="explanation-box">
              <Info size={16} />
              <p>{detail.alert.explanation}</p>
            </div>

            <h3 className="subsection-title">Contributing factors</h3>
            <FactorList factorsJson={detail.alert.factorsJson} />

            <h3 className="subsection-title">Review decisions</h3>
            {detail.decisions.length === 0 ? (
              <EmptyState message="No review decisions recorded yet." />
            ) : (
              <ul className="timeline">
                {detail.decisions.map((decision) => (
                  <li key={decision.id}>
                    <div className="timeline-head">
                      <Badge value={decision.decision} />
                      <span>{decision.reviewer}</span>
                      <span className="muted">{dateTime(decision.decidedAt)}</span>
                    </div>
                    {decision.comments && <p>{decision.comments}</p>}
                  </li>
                ))}
              </ul>
            )}

            {canReview && (
              <form className="review-form" onSubmit={review}>
                <label className="field">
                  <span>Decision</span>
                  <select name="decision" className="input" defaultValue="INVESTIGATE" required>
                    {REVIEW_DECISIONS.map((decision) => (
                      <option key={decision} value={decision}>{titleCase(decision)}</option>
                    ))}
                  </select>
                </label>
                <label className="field field-grow">
                  <span>Comments</span>
                  <input name="comments" placeholder="Rationale and next steps" />
                </label>
                <button type="submit" className="btn btn-primary" disabled={busy === "review"}>
                  {busy === "review" ? <Loader2 className="spin" size={15} /> : <AlertTriangle size={15} />}
                  Record decision
                </button>
              </form>
            )}
            {actionError && <div className="form-error">{actionError}</div>}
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

function FactorList({ factorsJson }: { factorsJson: string | null }) {
  if (!factorsJson) return <EmptyState message="No factor explanation supplied." />;
  let factors: Array<Record<string, unknown>> = [];
  try {
    const parsed = JSON.parse(factorsJson);
    if (Array.isArray(parsed)) factors = parsed;
  } catch {
    return <p className="fine-print">{factorsJson}</p>;
  }
  if (factors.length === 0) return <EmptyState message="No factor explanation supplied." />;
  return (
    <div className="factor-list">
      {factors.map((factor, index) => {
        const name = String(factor.factor ?? factor.name ?? `Factor ${index + 1}`);
        const value = factor.value as number | string | undefined;
        const contribution = factor.contribution as number | undefined;
        const impact = factor.impact as number | undefined;
        return (
          <div key={`${name}-${index}`} className="factor-row">
            <span className="factor-name">{name}</span>
            <span className="factor-value">
              {typeof value === "number" ? value.toLocaleString(undefined, { maximumFractionDigits: 4 }) : value ?? "—"}
            </span>
            {contribution != null && (
              <span className="factor-tag">contribution {percent(contribution * 100)}</span>
            )}
            {impact != null && <span className="factor-tag">impact {impact.toFixed(4)}</span>}
          </div>
        );
      })}
    </div>
  );
}
