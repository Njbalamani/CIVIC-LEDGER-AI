import { useEffect, useState } from "react";
import {
  Area,
  AreaChart,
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
import { Building2, Mail, RefreshCw } from "lucide-react";
import { api } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { currency, monthLabel, percent, titleCase, cx } from "../lib/format";
import { CHART_COLORS, axisTick, gridStroke, tooltipStyle } from "../lib/colors";
import type { Department, DepartmentDetail, FiscalYear } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { StatCard } from "../components/StatCard";
import { ProgressBar } from "../components/ProgressBar";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

export function Departments() {
  const [year, setYear] = useState<number | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);

  const fiscalYears = useAsync(
    () => api.get<FiscalYear[]>("/fiscal-years").then((r) => r.data),
    []
  );
  const departments = useAsync(
    () => api.get<Department[]>("/departments").then((r) => r.data),
    []
  );

  useEffect(() => {
    if (year === null && fiscalYears.data?.length) {
      const open = fiscalYears.data.find((fy) => fy.status === "OPEN") || fiscalYears.data[0];
      setYear(open.year);
    }
  }, [fiscalYears.data, year]);

  useEffect(() => {
    if (selectedId === null && departments.data?.length) {
      setSelectedId(departments.data[0].id);
    }
  }, [departments.data, selectedId]);

  const detail = useAsync(
    () =>
      api
        .get<DepartmentDetail>(`/analytics/departments/${selectedId}`, {
          params: year ? { year } : {},
        })
        .then((r) => r.data),
    [selectedId, year],
    selectedId !== null && year !== null
  );

  const selectedDept = (departments.data || []).find((dept) => dept.id === selectedId) || null;
  const data = detail.data;

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Departmental insight"
        title="Departments"
        subtitle="Drill into each department's allocation, spending mix, and monthly execution."
        actions={
          <select
            className="input"
            value={year ?? ""}
            onChange={(event) => setYear(Number(event.target.value))}
            aria-label="Fiscal year"
          >
            {(fiscalYears.data || []).map((fy) => (
              <option key={fy.id} value={fy.year}>FY {fy.year} — {titleCase(fy.status)}</option>
            ))}
          </select>
        }
      />

      {departments.loading && <Loading label="Loading departments" />}
      {departments.error && <ErrorState message={departments.error} onRetry={departments.reload} />}

      {!departments.loading && !departments.error && (
        <div className="split-layout">
          <Panel
            title="Departments"
            subtitle={`${(departments.data || []).length} active units`}
            actions={
              <button type="button" className="btn btn-ghost btn-sm" onClick={departments.reload}>
                <RefreshCw size={14} />
              </button>
            }
            bodyClassName="panel-flush"
          >
            <div className="dept-list">
              {(departments.data || []).map((dept) => {
                const row = data && dept.id === selectedId ? data : null;
                return (
                  <button
                    key={dept.id}
                    type="button"
                    className={cx("dept-row", dept.id === selectedId && "dept-row-active")}
                    onClick={() => setSelectedId(dept.id)}
                  >
                    <div className="dept-row-head">
                      <span className="dept-code">{dept.code}</span>
                      <strong>{dept.name}</strong>
                    </div>
                    {row ? (
                      <>
                        <div className="dept-row-meta">
                          <span>{currency(row.spent, true)} spent</span>
                          <span>{percent(row.utilizationPercent)}</span>
                        </div>
                        <ProgressBar value={row.utilizationPercent} />
                      </>
                    ) : (
                      <span className="muted">Select to load spending</span>
                    )}
                  </button>
                );
              })}
            </div>
          </Panel>

          <div className="stack-sm">
            {detail.loading && <Loading label="Loading department detail" />}
            {detail.error && <ErrorState message={detail.error} onRetry={detail.reload} />}

            {data && (
              <>
                <Panel
                  title={data.departmentName}
                  subtitle={selectedDept?.description || "Department financial performance"}
                  actions={selectedDept?.contactEmail ? (
                    <a className="btn btn-ghost btn-sm" href={`mailto:${selectedDept.contactEmail}`}>
                      <Mail size={14} /> Contact
                    </a>
                  ) : undefined}
                >
                  <div className="stat-grid stat-grid-3">
                    <StatCard label="Budget" value={currency(data.budget)} icon={<Building2 size={17} />} tone="accent" />
                    <StatCard label="Spent" value={currency(data.spent)} hint={`${percent(data.utilizationPercent)} utilised`} />
                    <StatCard
                      label="Remaining"
                      value={currency(data.budget - data.spent)}
                      tone={data.budget - data.spent < 0 ? "danger" : "positive"}
                    />
                  </div>
                </Panel>

                <div className="grid-2">
                  <Panel title="Spending mix" subtitle="Category distribution for this department">
                    {data.categories.length === 0 ? (
                      <EmptyState message="No category spending recorded." />
                    ) : (
                      <div className="chart chart-sm">
                        <ResponsiveContainer width="100%" height="100%">
                          <PieChart>
                            <Pie
                              data={data.categories}
                              dataKey="amount"
                              nameKey="category"
                              innerRadius={48}
                              outerRadius={82}
                              paddingAngle={2}
                            >
                              {data.categories.map((entry, index) => (
                                <Cell key={entry.category} fill={CHART_COLORS[index % CHART_COLORS.length]} />
                              ))}
                            </Pie>
                            <Tooltip contentStyle={tooltipStyle} formatter={(value: number) => currency(value)} />
                            <Legend wrapperStyle={{ fontSize: 11 }} />
                          </PieChart>
                        </ResponsiveContainer>
                      </div>
                    )}
                  </Panel>

                  <Panel title="Monthly execution" subtitle="Recorded expenditure per month">
                    {data.monthlyTrend.length === 0 ? (
                      <EmptyState message="No monthly spend recorded." />
                    ) : (
                      <div className="chart chart-sm">
                        <ResponsiveContainer width="100%" height="100%">
                          <AreaChart data={data.monthlyTrend}>
                            <defs>
                              <linearGradient id="deptTrend" x1="0" y1="0" x2="0" y2="1">
                                <stop offset="5%" stopColor="#a78bfa" stopOpacity={0.4} />
                                <stop offset="95%" stopColor="#a78bfa" stopOpacity={0.02} />
                              </linearGradient>
                            </defs>
                            <CartesianGrid stroke={gridStroke} vertical={false} />
                            <XAxis dataKey="month" tick={axisTick} tickFormatter={monthLabel} />
                            <YAxis tick={axisTick} tickFormatter={(value) => currency(value as number, true)} width={60} />
                            <Tooltip
                              contentStyle={tooltipStyle}
                              labelFormatter={monthLabel}
                              formatter={(value: number) => currency(value)}
                            />
                            <Area type="monotone" dataKey="amount" stroke="#a78bfa" strokeWidth={2} fill="url(#deptTrend)" />
                          </AreaChart>
                        </ResponsiveContainer>
                      </div>
                    )}
                  </Panel>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
