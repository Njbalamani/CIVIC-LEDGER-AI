# Financial calculations

All monetary values are `BigDecimal` with scale 4 and `HALF_UP` rounding
(`Money.amount`). Percentages use scale 2 and `HALF_UP` (`Money.percent`). The database
stores `NUMERIC(19,4)`. Nulls are treated as zero for aggregation helpers.

## Budget basics

- **Budget total for a year** = sum of `budget.total_amount` where status is `APPROVED`,
  `REVISED` or `CLOSED`. Draft, pending-approval, and rejected budgets are excluded.
- **Allocated amount** = sum of child allocations for a budget.
- **Allocation rule**: a new allocation is rejected if
  `existing allocations + requested > budget total` (HTTP 409). Allocations may only be
  added while the budget is `DRAFT`.
- **Revision flow**: revisions require a non-draft budget. Requesting stores
  `previous_amount`, `new_amount`, reason, requester and `PENDING` status. Approval sets
  the budget total to `new_amount` (history preserved); rejection leaves the total
  unchanged. Deciding twice is rejected (409).

## Utilisation

```
utilisationPercent = expenditures / budgetTotal * 100
```

- Numeric result scale 2, half-up.
- If the budget total is null or zero, utilisation is `0.00`.
- The same formula is used for department rows, budget detail rows and projects
  (`spent / approvedBudget`).
- Department budget and spend rows are aggregated from approved budget totals and all
  recorded expenditures for the selected fiscal year.
- Category and monthly spend series sum the same expenditure records by
  `spending_category` and `YYYY-MM` respectively.

## Executive KPIs (`GET /api/analytics/overview`)

| KPI | Rule |
| --- | ---- |
| `totalBudget` | Approved/revised/closed budget totals for the year |
| `totalExpenditure` | All recorded expenditures for the year |
| `budgetUtilizationPercent` | `totalExpenditure / totalBudget * 100`, scale 2 |
| `totalContractValue` | Sum of contract `value` where status ≠ `TERMINATED` (all time) |
| `totalPaid` | Sum of payment `amount` where status = `PAID` (all time) |
| `openAlerts` | Alerts with status `OPEN` |
| `criticalAlerts` | Alerts with severity `CRITICAL` (any status) |
| `openAuditCases` | Audit cases `OPEN` + `IN_PROGRESS` |
| `amountAtRisk` | Sum of audit-finding `amount_at_risk` where status ≠ `RESOLVED` |

`totalContractValue`, `totalPaid` and `amountAtRisk` are intentionally lifetime figures,
not restricted to the selected fiscal year. The dashboard labels them as such.

## Public portal

`GET /api/public/overview` publishes only:

- approved/revised/closed budget totals for the year,
- recorded expenditures,
- utilisation,
- department count, project count, active tender count,
- department/category/monthly aggregates,
- published projects and reports.

It includes a `dataNote` stating that the data is a synthetic demonstration dataset.
Internal identifiers, audit notes and unreviewed AI findings are not published.

## Duplicate-invoice corroboration

Independent of the AI service, the backend groups recorded payments:

```
group by (vendor_id, invoice_number)
having count(*) > 1
```

Each group produces at most one `DUPLICATE_PAYMENT` alert per vendor, skipped when an
equivalent alert already exists. The AI service additionally flags repeated invoice
references within expenditures and identical amounts paid close together under different
references. Both are review signals only.

## Project finance

- `currentExpenditure` = sum of expenditures linked to the project.
- `utilisation` = `currentExpenditure / approvedBudget * 100` (0 when budget is zero).
- Progress is updated explicitly; values above 100 are rejected. Completing all milestones
  may set progress to 100.
- Project risk output uses the cost ratio, progress, milestone delay and schedule slip
  features described in [AI evaluation](AI_EVALUATION.md); it is a probability estimate,
  not an accounting result.

## Forecasting

The AI service fits an ordinary least squares trend on the ordered monthly spend series.
It projects the remaining months (up to 12), clamps negative future values to zero, and
reports:

```
projectedYearEnd = sum(actual months) + sum(projected future months)
```

The explanation compares the projection with the approved budget and states that
forecasts are estimates, not commitments. With fewer than two monthly points the last
value is repeated for the remaining months.

## Currency and precision

- Payments store a currency code, but the demo does not perform FX conversion. Aggregates
  assume comparable amounts and should not be read as a multi-currency valuation.
- Intermediate arithmetic uses `BigDecimal`; AI JSON values are converted to
  `BigDecimal` for display, so binary floating-point noise is not shown as official money.
- Percentages are display helpers; calculations never depend on rounded percentages.
