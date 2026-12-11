import { useMemo, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  ArrowRight,
  Building2,
  CalendarDays,
  FileText,
  FolderKanban,
  Landmark,
  Search,
  ShieldAlert,
  Wallet,
} from "lucide-react";
import { api } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { currency, date, monthLabel, percent, titleCase } from "../lib/format";
import { CHART_COLORS, axisTick, gridStroke, tooltipStyle } from "../lib/colors";
import type { PublicOverview, PublicTender } from "../types";
import { ErrorState, Loading } from "../components/StateBlocks";
import { Badge } from "../components/Badge";
import { ProgressBar } from "../components/ProgressBar";

const YEARS = [2026, 2025];

export function PublicPortal() {
  const [year, setYear] = useState(2026);
  const [query, setQuery] = useState("");

  const overview = useAsync(
    () => api.get<PublicOverview>("/public/overview", { params: { year } }).then((r) => r.data),
    [year]
  );

  const procurement = useAsync(
    () => api.get<PublicTender[]>("/public/procurement").then((r) => r.data),
    []
  );

  const tenders = useMemo(() => {
    const rows = procurement.data || [];
    const term = query.trim().toLowerCase();
    if (!term) return rows;
    return rows.filter(
      (row) =>
        row.title.toLowerCase().includes(term) ||
        row.tenderNumber.toLowerCase().includes(term) ||
        row.departmentName.toLowerCase().includes(term)
    );
  }, [procurement.data, query]);

  const data = overview.data;

  return (
    <div className="public-shell">
      <header className="public-nav">
        <div className="brand">
          <span className="brand-mark">CL</span>
          <div className="brand-text">
            <strong>CivicLedger</strong>
            <span>Public Transparency Portal</span>
          </div>
        </div>
        <nav className="public-nav-links">
          <a href="#overview">Overview</a>
          <a href="#projects">Projects</a>
          <a href="#procurement">Procurement</a>
          <a href="#reports">Reports</a>
        </nav>
        <Link to="/login" className="btn btn-primary btn-sm">
          Sign in <ArrowRight size={14} />
        </Link>
      </header>

      <main className="public-main">
        <section className="public-hero" id="overview">
          <div>
            <span className="eyebrow">Open government finance</span>
            <h1>Where public money goes.</h1>
            <p>
              Explore published budgets, departmental spending, capital projects, and
              procurement opportunities from the CivicLedger demonstration dataset.
            </p>
          </div>
          <div className="year-switch" role="group" aria-label="Fiscal year">
            {YEARS.map((option) => (
              <button
                key={option}
                type="button"
                className={option === year ? "year-btn year-btn-active" : "year-btn"}
                onClick={() => setYear(option)}
              >
                FY {option}
              </button>
            ))}
          </div>
        </section>

        {data?.dataNote && (
          <div className="data-note">
            <ShieldAlert size={18} />
            <span>{data.dataNote}</span>
          </div>
        )}

        {overview.loading && <Loading label="Loading public accounts" />}
        {overview.error && <ErrorState message={overview.error} onRetry={overview.reload} />}

        {data && (
          <>
            <section className="public-kpis">
              <PublicKpi icon={<Wallet size={18} />} label="Published budget" value={currency(data.publishedBudget)} />
              <PublicKpi
                icon={<Landmark size={18} />}
                label="Recorded expenditure"
                value={currency(data.publishedExpenditure)}
                hint={`${percent(data.utilizationPercent)} utilised`}
              />
              <PublicKpi icon={<Building2 size={18} />} label="Departments" value={String(data.departmentCount)} />
              <PublicKpi icon={<FolderKanban size={18} />} label="Public projects" value={String(data.projectCount)} />
              <PublicKpi icon={<FileText size={18} />} label="Active tenders" value={String(data.activeTenders)} />
            </section>

            <section className="public-charts">
              <div className="panel">
                <header className="panel-header">
                  <div>
                    <h2 className="panel-title">Departmental budget vs spend</h2>
                    <p className="panel-subtitle">Approved allocations against recorded expenditure</p>
                  </div>
                </header>
                <div className="chart">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={data.departmentSpending} barGap={4}>
                      <CartesianGrid stroke={gridStroke} vertical={false} />
                      <XAxis dataKey="departmentName" tick={axisTick} interval={0} angle={-12} dy={8} height={48} />
                      <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={70} />
                      <Tooltip
                        contentStyle={tooltipStyle}
                        formatter={(value: number) => currency(value)}
                      />
                      <Legend wrapperStyle={{ fontSize: 12 }} />
                      <Bar dataKey="budget" name="Budget" fill="#38bdf8" radius={[4, 4, 0, 0]} />
                      <Bar dataKey="spent" name="Spent" fill="#34d399" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="panel">
                <header className="panel-header">
                  <div>
                    <h2 className="panel-title">Spending by category</h2>
                    <p className="panel-subtitle">Share of published expenditure</p>
                  </div>
                </header>
                <div className="chart">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={data.categorySpending}
                        dataKey="amount"
                        nameKey="category"
                        innerRadius={58}
                        outerRadius={92}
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
              </div>

              <div className="panel panel-wide">
                <header className="panel-header">
                  <div>
                    <h2 className="panel-title">Monthly expenditure trend</h2>
                    <p className="panel-subtitle">Recorded spend across the fiscal year</p>
                  </div>
                </header>
                <div className="chart">
                  <ResponsiveContainer width="100%" height="100%">
                    <AreaChart data={data.monthlyTrend}>
                      <defs>
                        <linearGradient id="publicTrend" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="5%" stopColor="#34d399" stopOpacity={0.45} />
                          <stop offset="95%" stopColor="#34d399" stopOpacity={0.02} />
                        </linearGradient>
                      </defs>
                      <CartesianGrid stroke={gridStroke} vertical={false} />
                      <XAxis dataKey="month" tick={axisTick} tickFormatter={monthLabel} />
                      <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={70} />
                      <Tooltip
                        contentStyle={tooltipStyle}
                        labelFormatter={monthLabel}
                        formatter={(value: number) => currency(value)}
                      />
                      <Area type="monotone" dataKey="amount" stroke="#34d399" strokeWidth={2} fill="url(#publicTrend)" />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              </div>
            </section>

            <section className="public-section" id="projects">
              <div className="section-head">
                <div>
                  <span className="eyebrow">Capital delivery</span>
                  <h2>Public projects</h2>
                </div>
              </div>
              <div className="project-grid">
                {data.projects.map((project) => (
                  <article key={project.id} className="public-project">
                    <div className="public-project-head">
                      <span className="project-code">{project.code}</span>
                      <Badge value={project.status} />
                    </div>
                    <h3>{project.name}</h3>
                    <p className="muted">{project.departmentName} · {project.location || "Location not published"}</p>
                    <ProgressBar value={project.progressPercent} showLabel />
                    <dl className="mini-facts">
                      <div>
                        <dt>Budget</dt>
                        <dd>{currency(project.approvedBudget)}</dd>
                      </div>
                      <div>
                        <dt>Spent</dt>
                        <dd>{currency(project.currentExpenditure)}</dd>
                      </div>
                      <div>
                        <dt>Planned end</dt>
                        <dd>{date(project.plannedEnd)}</dd>
                      </div>
                    </dl>
                  </article>
                ))}
              </div>
            </section>

            <section className="public-section" id="procurement">
              <div className="section-head">
                <div>
                  <span className="eyebrow">Open opportunities</span>
                  <h2>Public procurement</h2>
                </div>
                <label className="search-box">
                  <Search size={16} />
                  <input
                    value={query}
                    onChange={(event) => setQuery(event.target.value)}
                    placeholder="Search tenders, departments, numbers"
                    aria-label="Search tenders"
                  />
                </label>
              </div>

              {procurement.loading && <Loading label="Loading tenders" />}
              {procurement.error && <ErrorState message={procurement.error} onRetry={procurement.reload} />}

              {!procurement.loading && !procurement.error && (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Tender</th>
                        <th>Department</th>
                        <th>Estimated value</th>
                        <th>Published</th>
                        <th>Closing</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {tenders.map((tender) => (
                        <tr key={tender.tenderNumber}>
                          <td>
                            <div className="cell-primary">{tender.title}</div>
                            <div className="cell-sub">{tender.tenderNumber}</div>
                          </td>
                          <td>{tender.departmentName}</td>
                          <td className="num">{currency(tender.estimatedValue)}</td>
                          <td>{date(tender.publishDate)}</td>
                          <td>{date(tender.closingDate)}</td>
                          <td><Badge value={tender.status} /></td>
                        </tr>
                      ))}
                      {tenders.length === 0 && (
                        <tr>
                          <td colSpan={6} className="empty-cell">No tenders match your search.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="public-section" id="reports">
              <div className="section-head">
                <div>
                  <span className="eyebrow">Published disclosures</span>
                  <h2>Reports</h2>
                </div>
              </div>
              <div className="report-grid">
                {data.reports.map((report) => (
                  <article key={report.id} className="public-report">
                    <div className="public-report-meta">
                      <Badge value={report.reportType} />
                      <span><CalendarDays size={14} /> {date(report.publishedAt)}</span>
                    </div>
                    <h3>{report.title}</h3>
                    <p>{report.summary}</p>
                    <footer>
                      <span className="muted">Published by {report.publishedBy}</span>
                      {report.documentRef && <span className="doc-ref">{report.documentRef}</span>}
                    </footer>
                  </article>
                ))}
              </div>
            </section>
          </>
        )}
      </main>

      <footer className="public-foot">
        <div>
          <strong>CivicLedger AI</strong>
          <span>Demonstration transparency portal · {titleCase("synthetic dataset")}</span>
        </div>
        <Link to="/login">Staff sign in</Link>
      </footer>
    </div>
  );
}

function PublicKpi({
  icon,
  label,
  value,
  hint,
}: {
  icon: ReactNode;
  label: string;
  value: string;
  hint?: string;
}) {
  return (
    <div className="public-kpi">
      <span className="public-kpi-icon">{icon}</span>
      <span className="public-kpi-label">{label}</span>
      <strong>{value}</strong>
      {hint && <span className="public-kpi-hint">{hint}</span>}
    </div>
  );
}
