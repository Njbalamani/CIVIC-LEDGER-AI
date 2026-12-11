import { useEffect, useState, type FormEvent } from "react";
import { CreditCard, Loader2, Plus, ReceiptText, RefreshCw } from "lucide-react";
import { api, errorMessage } from "../lib/api";
import { useAsync } from "../lib/hooks";
import { useAuth } from "../lib/auth";
import { currency, date, titleCase } from "../lib/format";
import { EXPENDITURE_STATUSES, SPENDING_CATEGORIES } from "../lib/options";
import type { Department, Expenditure, FiscalYear, Payment, Vendor } from "../types";
import { PageHeader } from "../components/PageHeader";
import { Panel } from "../components/Panel";
import { Badge } from "../components/Badge";
import { Modal } from "../components/Modal";
import { StatCard } from "../components/StatCard";
import { EmptyState, ErrorState, Loading } from "../components/StateBlocks";

type Tab = "expenditures" | "payments";

export function Expenditures() {
  const { hasRole } = useAuth();
  const canEdit = hasRole("FINANCE_ADMIN", "DEPARTMENT_OFFICER");

  const [tab, setTab] = useState<Tab>("expenditures");
  const [fyId, setFyId] = useState<number | null>(null);
  const [deptId, setDeptId] = useState<string>("");
  const [createOpen, setCreateOpen] = useState(false);
  const [payOpen, setPayOpen] = useState(false);
  const [busy, setBusy] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const fiscalYears = useAsync(() => api.get<FiscalYear[]>("/fiscal-years").then((r) => r.data), []);
  const departments = useAsync(() => api.get<Department[]>("/departments").then((r) => r.data), []);
  const vendors = useAsync(() => api.get<Vendor[]>("/vendors").then((r) => r.data), []);

  useEffect(() => {
    if (fyId === null && fiscalYears.data?.length) {
      const open = fiscalYears.data.find((fy) => fy.status === "OPEN") || fiscalYears.data[0];
      setFyId(open.id);
    }
  }, [fiscalYears.data, fyId]);

  const expenditures = useAsync(
    () =>
      api
        .get<Expenditure[]>("/expenditures", {
          params: {
            ...(fyId ? { fiscalYearId: fyId } : {}),
            ...(deptId ? { departmentId: Number(deptId) } : {}),
          },
        })
        .then((r) => r.data),
    [fyId, deptId],
    fyId !== null
  );

  const payments = useAsync(
    () => api.get<Payment[]>("/payments").then((r) => r.data),
    [tab],
    tab === "payments"
  );

  async function createExpenditure(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("create");
    setFormError(null);
    try {
      await api.post("/expenditures", {
        departmentId: Number(form.get("departmentId")),
        fiscalYearId: Number(form.get("fiscalYearId")),
        vendorId: form.get("vendorId") ? Number(form.get("vendorId")) : null,
        category: form.get("category"),
        amount: Number(form.get("amount")),
        expenditureDate: form.get("expenditureDate"),
        description: form.get("description") || null,
        invoiceReference: form.get("invoiceReference") || null,
        paymentReference: form.get("paymentReference") || null,
        status: form.get("status"),
      });
      formEl.reset();
      setCreateOpen(false);
      expenditures.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  async function createPayment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formEl = event.currentTarget;
    const form = new FormData(formEl);
    setBusy("pay");
    setFormError(null);
    try {
      await api.post("/payments", {
        vendorId: Number(form.get("vendorId")),
        invoiceNumber: form.get("invoiceNumber") || null,
        amount: Number(form.get("amount")),
        currency: form.get("currency") || "USD",
        paymentDate: form.get("paymentDate"),
        reference: form.get("reference") || null,
        description: form.get("description") || null,
      });
      formEl.reset();
      setPayOpen(false);
      payments.reload();
    } catch (error) {
      setFormError(errorMessage(error));
    } finally {
      setBusy(null);
    }
  }

  const rows = expenditures.data || [];
  const visibleRows = rows.slice(0, 100);
  const total = rows.reduce((sum, row) => sum + row.amount, 0);
  const largest = rows.reduce((max, row) => Math.max(max, row.amount), 0);
  const paymentsTotal = (payments.data || []).reduce((sum, row) => sum + row.amount, 0);

  return (
    <div className="stack">
      <PageHeader
        eyebrow="Expenditure oversight"
        title="Expenditures & payments"
        subtitle="Track committed and paid spending by department, category, and vendor."
        actions={
          canEdit ? (
            <div className="header-actions">
              <button type="button" className="btn btn-ghost" onClick={() => { setFormError(null); setPayOpen(true); }}>
                <CreditCard size={15} /> Record payment
              </button>
              <button type="button" className="btn btn-primary" onClick={() => { setFormError(null); setCreateOpen(true); }}>
                <Plus size={15} /> New expenditure
              </button>
            </div>
          ) : undefined
        }
      />

      <div className="toolbar">
        <div className="tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={tab === "expenditures"}
            className={tab === "expenditures" ? "tab tab-active" : "tab"}
            onClick={() => setTab("expenditures")}
          >
            <ReceiptText size={15} /> Expenditures
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "payments"}
            className={tab === "payments" ? "tab tab-active" : "tab"}
            onClick={() => setTab("payments")}
          >
            <CreditCard size={15} /> Payments
          </button>
        </div>

        {tab === "expenditures" && (
          <div className="toolbar-filters">
            <select className="input" value={fyId ?? ""} onChange={(e) => setFyId(Number(e.target.value))} aria-label="Fiscal year">
              {(fiscalYears.data || []).map((fy) => (
                <option key={fy.id} value={fy.id}>FY {fy.year}</option>
              ))}
            </select>
            <select className="input" value={deptId} onChange={(e) => setDeptId(e.target.value)} aria-label="Department">
              <option value="">All departments</option>
              {(departments.data || []).map((dept) => (
                <option key={dept.id} value={dept.id}>{dept.name}</option>
              ))}
            </select>
          </div>
        )}
      </div>

      {tab === "expenditures" && (
        <>
          <section className="stat-grid stat-grid-3">
            <StatCard label="Filtered expenditure" value={currency(total)} hint={`${rows.length} records`} tone="accent" />
            <StatCard label="Largest single item" value={currency(largest)} hint="Review context in the record" tone="warning" />
            <StatCard label="Departments in view" value={deptId ? "1" : String(departments.data?.length || 0)} />
          </section>

          {expenditures.loading && <Loading label="Loading expenditures" />}
          {expenditures.error && <ErrorState message={expenditures.error} onRetry={expenditures.reload} />}

          {!expenditures.loading && !expenditures.error && (
            <Panel
              title="Expenditure ledger"
              subtitle={rows.length > 100 ? `Showing first 100 of ${rows.length} records` : "All matching records"}
              actions={<button type="button" className="btn btn-ghost btn-sm" onClick={expenditures.reload}><RefreshCw size={14} /></button>}
              bodyClassName="panel-flush"
            >
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Department</th>
                      <th>Vendor</th>
                      <th>Category</th>
                      <th>Invoice</th>
                      <th className="num">Amount</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {visibleRows.map((row) => (
                      <tr key={row.id}>
                        <td>{date(row.expenditureDate)}</td>
                        <td>{row.departmentName}</td>
                        <td>
                          <div className="cell-primary">{row.vendorName || "—"}</div>
                          {row.projectName && <div className="cell-sub">{row.projectName}</div>}
                        </td>
                        <td>{titleCase(row.category)}</td>
                        <td className="cell-mono">{row.invoiceReference || "—"}</td>
                        <td className="num">{currency(row.amount)}</td>
                        <td><Badge value={row.status} /></td>
                      </tr>
                    ))}
                    {visibleRows.length === 0 && (
                      <tr><td colSpan={7} className="empty-cell">No expenditures match the current filters.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      {tab === "payments" && (
        <>
          <section className="stat-grid stat-grid-3">
            <StatCard label="Payments recorded" value={String(payments.data?.length || 0)} tone="accent" />
            <StatCard label="Payment value" value={currency(paymentsTotal)} />
            <StatCard label="Pending review" value={String((payments.data || []).filter((p) => p.status === "PENDING").length)} tone="warning" />
          </section>

          {payments.loading && <Loading label="Loading payments" />}
          {payments.error && <ErrorState message={payments.error} onRetry={payments.reload} />}

          {!payments.loading && !payments.error && (
            <Panel title="Payment register" subtitle="Invoices settled against contracts and procurements" bodyClassName="panel-flush">
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Date</th>
                      <th>Vendor</th>
                      <th>Invoice</th>
                      <th className="num">Amount</th>
                      <th>Currency</th>
                      <th>Status</th>
                      <th>Reference</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(payments.data || []).map((row) => (
                      <tr key={row.id}>
                        <td>{date(row.paymentDate)}</td>
                        <td>{row.vendorName}</td>
                        <td className="cell-mono">{row.invoiceNumber || "—"}</td>
                        <td className="num">{currency(row.amount)}</td>
                        <td>{row.currency}</td>
                        <td><Badge value={row.status} /></td>
                        <td className="cell-mono">{row.reference || "—"}</td>
                      </tr>
                    ))}
                    {(payments.data || []).length === 0 && (
                      <tr><td colSpan={7} className="empty-cell">No payments recorded.</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </Panel>
          )}
        </>
      )}

      <Modal
        open={createOpen}
        title="Record expenditure"
        onClose={() => setCreateOpen(false)}
        wide
        footer={
          <button type="submit" form="create-expenditure" className="btn btn-primary" disabled={busy === "create"}>
            {busy === "create" ? <Loader2 className="spin" size={15} /> : <Plus size={15} />} Save expenditure
          </button>
        }
      >
        <form id="create-expenditure" className="form grid-form" onSubmit={createExpenditure}>
          <label className="field">
            <span>Fiscal year</span>
            <select name="fiscalYearId" className="input" defaultValue={fyId ?? ""} required>
              {(fiscalYears.data || []).map((fy) => (
                <option key={fy.id} value={fy.id}>FY {fy.year}</option>
              ))}
            </select>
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
            <span>Vendor</span>
            <select name="vendorId" className="input" defaultValue="">
              <option value="">No vendor</option>
              {(vendors.data || []).map((vendor) => (
                <option key={vendor.id} value={vendor.id}>{vendor.name}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Category</span>
            <select name="category" className="input" defaultValue="OPERATIONS" required>
              {SPENDING_CATEGORIES.map((category) => (
                <option key={category} value={category}>{titleCase(category)}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Amount (USD)</span>
            <input name="amount" type="number" min={0.01} step="0.01" required />
          </label>
          <label className="field">
            <span>Date</span>
            <input name="expenditureDate" type="date" required />
          </label>
          <label className="field">
            <span>Status</span>
            <select name="status" className="input" defaultValue="PAID">
              {EXPENDITURE_STATUSES.map((status) => (
                <option key={status} value={status}>{titleCase(status)}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Invoice reference</span>
            <input name="invoiceReference" placeholder="INV-2026-0001" />
          </label>
          <label className="field">
            <span>Payment reference</span>
            <input name="paymentReference" placeholder="PAY-2026-0001" />
          </label>
          <label className="field field-span">
            <span>Description</span>
            <textarea name="description" rows={2} placeholder="Purpose of this expenditure" />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>

      <Modal
        open={payOpen}
        title="Record payment"
        onClose={() => setPayOpen(false)}
        footer={
          <button type="submit" form="create-payment" className="btn btn-primary" disabled={busy === "pay"}>
            {busy === "pay" ? <Loader2 className="spin" size={15} /> : <CreditCard size={15} />} Save payment
          </button>
        }
      >
        <form id="create-payment" className="form grid-form" onSubmit={createPayment}>
          <label className="field field-span">
            <span>Vendor</span>
            <select name="vendorId" className="input" required defaultValue="">
              <option value="" disabled>Select vendor</option>
              {(vendors.data || []).map((vendor) => (
                <option key={vendor.id} value={vendor.id}>{vendor.name}</option>
              ))}
            </select>
          </label>
          <label className="field">
            <span>Amount</span>
            <input name="amount" type="number" min={0.01} step="0.01" required />
          </label>
          <label className="field">
            <span>Currency</span>
            <input name="currency" defaultValue="USD" maxLength={3} required />
          </label>
          <label className="field">
            <span>Payment date</span>
            <input name="paymentDate" type="date" required />
          </label>
          <label className="field">
            <span>Invoice number</span>
            <input name="invoiceNumber" placeholder="INV-2026-0001" />
          </label>
          <label className="field field-span">
            <span>Reference</span>
            <input name="reference" placeholder="Bank reference" />
          </label>
          <label className="field field-span">
            <span>Description</span>
            <textarea name="description" rows={2} />
          </label>
          {formError && <div className="form-error field-span">{formError}</div>}
        </form>
      </Modal>
    </div>
  );
}
