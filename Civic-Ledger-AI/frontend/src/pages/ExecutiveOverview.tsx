import { useEffect, useState } from "react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ComposedChart,
  Legend,
  Line,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  AlertTriangle,
  Building2,
  CircleDollarSign,
  FolderKanban,
  Landmark,
  Loader2,
  ShieldAlert,
  Sparkles,
  TrendingUp,
  Wallet,
} from "lucide-react";
import { api } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { currency, monthLabel, percent, titleCase, cx } from "../lib/format";
import { CHART_COLORS, SEVERITY_COLORS, axisTick, gridStroke, tooltipStyle } from "../lib/colors";
import { PageHeader } from "../components/PageHeader";
import { StatCard } from "../components/StatCard";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { Department3D } from "../components/Department3D";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";
import { errorMessage } from "../lib/api";
import type { BudgetForecast, ExecutiveOverview, FiscalYear } from "../types";

interface AiSummary {
  summary: string;
  highlights: string[];
  model_version?: string;
  disclaimer?: string;
}

export function ExecutiveOverview() {
  const [year, setYear] = useState<number | null>(null);
  const [forecast, setForecast] = useState<BudgetForecast | null>(null);
  const [forecastBusy, setForecastBusy] = useState(false);
  const [forecastError, setForecastError] = useState<string | null>(null);
  const [summary, setSummary] = useState<AiSummary | null>(null);
  const [summaryBusy, setSummaryBusy] = useState(false);
  const [summaryError, setSummaryError] = useState<string | null>(null);

  const fiscalYears = useAsync(
    () => api.get<FiscalYear[]>("/fiscal-years").then((r) => r.data),
    []
  );

  useEffect(() => {
    if (year === null && fiscalYears.data?.length) {
      const open = fiscalYears.data.find((fy) => fy.status === "OPEN") || fiscalYears.data[0];
      setYear(open.year);
    }
  }, [fiscalYears.data, year]);

  const overview = useAsync(
    () =>
      api
        .get<ExecutiveOverview>("/analytics/overview", { params: year ? { year } : {} })
        .then((r) => r.data),
    [year],
    year !== null
  );

  useEffect(() => {
    setForecast(null);
    setSummary(null);
    setForecastError(null);
    setSummaryError(null);
  }, [year]);

  async function runForecast() {
    setForecastBusy(true);
    setForecastError(null);
    try {
      const response = await api.post<BudgetForecast>("/analytics/forecast", null, {
        params: year ? { year } : {},
      });
      setForecast(response.data);
    } catch (error) {
      setForecastError(errorMessage(error));
    } finally {
      setForecastBusy(false);
    }
  }

  async function runSummary() {
    setSummaryBusy(true);
    setSummaryError(null);
    try {
      const response = await api.post<AiSummary>("/analytics/summarize", null, {
        params: year ? { year } : {},
      });
      setSummary(response.data);
    } catch (error) {
      setSummaryError(errorMessage(error));
    } finally {
      setSummaryBusy(false);
    }
  }

  const data = overview.data;

  const forecastData = forecast
    ? forecast.points.map((point) => ({
        month: monthLabel(point.month),
        actual: point.actual,
        forecast: point.forecast,
      }))
    : [];

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Executive overview"
        title="Financial position at a glance"
        subtitle="Consolidated budget execution, oversight signals, and delivery status across all departments."
        actions={
          <div className="year-switch" role="group" aria-label="Fiscal year">
            {(fiscalYears.data || []).map((fy) => (
              <button
                key={fy.id}
                type="button"
                className={cx("year-btn", fy.year === year && "year-btn-active")}
                onClick={() => setYear(fy.year)}
              >
                FY {fy.year}
                <span className="year-status">{titleCase(fy.status)}</span>
              </button>
            ))}
          </div>
        }
      />

      {overview.loading && <Loading label="Loading financial overview" />}
      {overview.error && <ErrorState message={overview.error} onRetry={overview.reload} />}

      {data && (
        <>
          <section className="stat-grid">
            <StatCard
              label="Approved budget"
              value={currency(data.totalBudget, true)}
              hint={`${data.departmentCount} departments · FY ${data.fiscalYear}`}
              icon={<Wallet size={18} />}
              tone="accent"
            />
            <StatCard
              label="Recorded expenditure"
              value={currency(data.totalExpenditure, true)}
              hint={`${percent(data.budgetUtilizationPercent)} of approved budget`}
              icon={<CircleDollarSign size={18} />}
              tone={data.budgetUtilizationPercent > 100 ? "danger" : "default"}
            />
            <StatCard
              label="Open anomaly alerts"
              value={data.openAlerts}
              hint={`${data.criticalAlerts} critical · signals for review`}
              icon={<ShieldAlert size={18} />}
              tone={data.criticalAlerts > 0 ? "danger" : "warning"}
            />
            <StatCard
              label="Amount under review"
              value={currency(data.amountAtRisk, true)}
              hint={`${data.openAuditCases} open audit case(s)`}
              icon={<Landmark size={18} />}
              tone="warning"
            />
            <StatCard
              label="Active projects"
              value={data.projectCount}
              hint={`${data.vendorCount} registered vendors`}
              icon={<FolderKanban size={18} />}
            />
            <StatCard
              label="Contract value"
              value={currency(data.totalContractValue, true)}
              hint={`${currency(data.totalPaid, true)} paid to date`}
              icon={<Building2 size={18} />}
            />
          </section>

          <section className="grid-2">
            <Panel
              title="Departmental budget vs spend"
              subtitle="Compare approved allocation with recorded expenditure"
            >
              <div className="chart">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.departmentSpending} barGap={3}>
                    <CartesianGrid stroke={gridStroke} vertical={false} />
                    <XAxis dataKey="departmentName" tick={axisTick} interval={0} angle={-10} dy={8} height={46} />
                    <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={64} />
                    <Tooltip contentStyle={tooltipStyle} formatter={(value: number) => currency(value)} />
                    <Legend wrapperStyle={{ fontSize: 12 }} />
                    <Bar dataKey="budget" name="Budget" fill="#38bdf8" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="spent" name="Spent" fill="#34d399" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </Panel>

            <Panel title="Spending by category" subtitle="Distribution of recorded expenditure">
              <div className="chart">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={data.categorySpending}
                      dataKey="amount"
                      nameKey="category"
                      innerRadius={54}
                      outerRadius={90}
                      paddingAngle={2}
                    >
                      {data.categorySpending.map((entry, index) => (
                        <Cell key={entry.category} fill={CHART_COLORS[index % CHART_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip contentStyle={tooltipStyle} formatter={(value: number) => currency(value)} />
                    <Legend wrapperStyle={{ fontSize: 12 }} />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </Panel>
          </section>

          <section className="grid-2">
            <Panel title="Monthly expenditure trend" subtitle="Recorded spend through the fiscal year">
              <div className="chart">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={data.monthlyTrend}>
                    <defs>
                      <linearGradient id="trendFill" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#22d3ee" stopOpacity={0.4} />
                        <stop offset="95%" stopColor="#22d3ee" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid stroke={gridStroke} vertical={false} />
                    <XAxis dataKey="month" tick={axisTick} tickFormatter={monthLabel} />
                    <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={64} />
                    <Tooltip
                      contentStyle={tooltipStyle}
                      labelFormatter={monthLabel}
                      formatter={(value: number) => currency(value)}
                    />
                    <Area type="monotone" dataKey="amount" stroke="#22d3ee" strokeWidth={2} fill="url(#trendFill)" />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </Panel>

            <Panel title="Alert posture" subtitle="Open anomaly signals by severity and status">
              <div className="alert-posture">
                {(data.alertsBySeverity.length === 0 && data.alertsByStatus.length === 0) ? (
                  <EmptyState message="No anomaly alerts recorded yet. Run detection from the Anomaly Center." />
                ) : (
                  <>
                    <div className="posture-group">
                      <span className="posture-label">By severity</span>
                      {data.alertsBySeverity.map((row) => (
                        <div key={row.label} className="posture-row">
                          <span className="dot" style={{ background: SEVERITY_COLORS[row.label] || "#64748b" }} />
                          <span>{titleCase(row.label)}</span>
                          <strong>{row.count}</strong>
                        </div>
                      ))}
                    </div>
                    <div className="posture-group">
                      <span className="posture-label">By status</span>
                      {data.alertsByStatus.map((row) => (
                        <div key={row.label} className="posture-row">
                          <Badge value={row.label} />
                          <strong>{row.count}</strong>
                        </div>
                      ))}
                    </div>
                  </>
                )}
              </div>
            </Panel>
          </section>

          <Panel
            title="Departmental spend — 3D view"
            subtitle="Bar height reflects approved budget; inner bar shows recorded spend"
          >
            <Department3D data={data.departmentSpending} />
          </Panel>

          <section className="grid-2">
            <Panel
              title="Budget forecast"
              subtitle="Trend-based projection to fiscal year end"
              actions={
                <button type="button" className="btn btn-ghost btn-sm" onClick={runForecast} disabled={forecastBusy}>
                  {forecastBusy ? <Loader2 className="spin" size={14} /> : <TrendingUp size={14} />}
                  {forecast ? "Refresh" : "Project spend"}
                </button>
              }
            >
              {forecastError && <div className="inline-error">{forecastError}</div>}
              {!forecast && !forecastError && (
                <EmptyState message="Generate a projection from recorded monthly expenditure." />
              )}
              {forecast && (
                <>
                  <div className="forecast-summary">
                    <div>
                      <span className="muted">Projected year-end</span>
                      <strong>{currency(forecast.projectedYearEnd)}</strong>
                    </div>
                    <Badge value={forecast.modelVersion} />
                  </div>
                  <div className="chart chart-sm">
                    <ResponsiveContainer width="100%" height="100%">
                      <ComposedChart data={forecastData}>
                        <CartesianGrid stroke={gridStroke} vertical={false} />
                        <XAxis dataKey="month" tick={axisTick} />
                        <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={64} />
                        <Tooltip contentStyle={tooltipStyle} formatter={(value: number) => currency(value)} />
                        <Legend wrapperStyle={{ fontSize: 12 }} />
                        <Line type="monotone" dataKey="actual" name="Actual" stroke="#34d399" strokeWidth={2} dot={false} />
                        <Line
                          type="monotone"
                          dataKey="forecast"
                          name="Forecast"
                          stroke="#f59e0b"
                          strokeWidth={2}
                          strokeDasharray="6 4"
                          dot={false}
                        />
                      </ComposedChart>
                    </ResponsiveContainer>
                  </div>
                  <p className="fine-print">{forecast.explanation}</p>
                </>
              )}
            </Panel>

            <Panel
              title="Executive brief"
              subtitle="Deterministic summary generated from current aggregates"
              actions={
                <button type="button" className="btn btn-ghost btn-sm" onClick={runSummary} disabled={summaryBusy}>
                  {summaryBusy ? <Loader2 className="spin" size={14} /> : <Sparkles size={14} />}
                  {summary ? "Regenerate" : "Generate brief"}
                </button>
              }
            >
              {summaryError && <div className="inline-error">{summaryError}</div>}
              {!summary && !summaryError && (
                <EmptyState message="Generate a concise brief of the current fiscal position." />
              )}
              {summary && (
                <div className="ai-brief">
                  <p className="ai-summary">{summary.summary}</p>
                  {Array.isArray(summary.highlights) && (
                    <ul className="ai-highlights">
                      {summary.highlights.map((item) => (
                        <li key={item}>{item}</li>
                      ))}
                    </ul>
                  )}
                  <div className="ai-foot">
                    <Badge value={summary.model_version || "template-summarizer"} />
                    {summary.disclaimer && <span>{summary.disclaimer}</span>}
                  </div>
                </div>
              )}
            </Panel>
          </section>

          <div className="disclaimer-strip">
            <AlertTriangle size={16} />
            <span>
              AI outputs are decision-support signals generated from synthetic demonstration data. They
              are not evidence of fraud, official findings, or audited figures.
            </span>
          </div>
        </>
      )}
    </div>
  );
}
