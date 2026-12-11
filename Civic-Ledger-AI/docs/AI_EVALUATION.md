# AI evaluation and limitations

> **Core principle:** every model output is a **review signal**, not proof of fraud,
> wrongdoing or an official finding. All published AI endpoints carry a disclaimer and
> require human review. Training and evaluation data is synthetic and clearly labelled.

## Service layout

- FastAPI application (`ai-service/app/main.py`) starts a `ModelRegistry` and a
  `FinancialAIEngine`, trains deterministic models at startup (seed 42) and persists
  registry metadata/metrics under `AI_MODEL_DIR` (`/data` in Docker).
- `GET /health`, `GET /models`, `GET /metrics`, `GET /history?limit=`
- `POST /detect/anomalies`, `/detect/duplicates`, `/forecast/budget`,
  `/analysis/procurement`, `/analysis/project-risk`, `/summarize/report`
- The backend is the only client; it forwards snake_case JSON and persists outcomes.

## Registered models

| Model | Version | Method | Synthetic dataset reference |
| ----- | ------- | ------ | --------------------------- |
| Expenditure anomaly | `isoforest-robustz-v1.2.0` | Isolation Forest + robust z-score blend | `synthetic-normal-expenditure-v1` (n=1800), labelled test n=640 |
| Project cost risk | `logreg-project-risk-v1.1.0` | Logistic regression | `synthetic-project-risk-v1` (n=1600, 75/25 split) |
| Budget forecast | `ols-budget-v1.1.0` | Ordinary least squares trend | Synthetic monthly series |
| Procurement screening | `rules-procurement-v1.0.0` | Transparent rules | Synthetic procurement records |
| Duplicate payments | `rules-duplicate-v1.0.0` | Invoice/amount/date grouping | Synthetic expenditure records |
| Narrative summary | `template-summarizer-v1.0.0` | Deterministic templates | Aggregated metrics (no free-form generation) |

Model versions are surfaced in API responses and the Anomalies UI registry table.

## Anomaly detection method

1. Amounts are log-transformed with `log1p`.
2. **Robust z-score** per category (fallback to all records when a category has fewer than
   four rows), using median and median absolute deviation; falls back to standard
   deviation, then zero.
3. **Isolation Forest**: 140 trees, `contamination=0.02`, `random_state=42`. The decision
   threshold is the 99th percentile of training anomaly scores.
4. A record becomes a signal when the composite score is at least 0.6 or the isolation
   score exceeds the threshold. Composite = max(z-based score, isolation-based score).
5. Severity bands: `CRITICAL ≥ 0.90`, `HIGH ≥ 0.75`, `MEDIUM ≥ 0.60`, `LOW ≥ 0.40`,
   otherwise `INFO`.
6. Additional signals:
   - **Vendor concentration**: top-3 vendor with ≥ 20 % of analysed spend and ≥ 3 records.
   - **Budget deviation**: department spend above the supplied approved budget.
   - **Duplicate payments**: repeated invoice reference, or identical amounts paid within
     three days under different references.
7. Alerts are de-duplicated and capped at 40 per run. The backend de-duplicates again by
   `(alert_type, expenditure_id)` or `(alert_type, vendor_id)` so re-runs are idempotent.

Each alert includes a human-readable explanation and a `factors` array with factor values
and contributions. The UI shows these factors and the model version beside the review
decision controls.

## Forecasting method

- Orders monthly points by `YYYY-MM`, fits OLS on the month index.
- Projects the remaining months to 12, clamps negative projections to zero.
- Compares the projected year-end total with the approved budget.
- With fewer than two points, repeats the last value.
- Returns `synthetic_training_data: true` and an evaluation note.

## Project risk method

Features: cost ratio, progress fraction, milestone-delay fraction and schedule-slip
fraction. The synthetic label generator is a logistic latent function with noise; the
model uses `max_iter=400`, `random_state=42`. Output is a probability with contributing
factors and a risk band, plus a disclaimer.

## Procurement screening

Transparent rules over procurement/tender/bid metadata (for example low bid counts,
award/estimate variance, missing competition, vendor concentration). Findings are
descriptive; they do not assert collusion.

## Metrics and how to read them

`GET http://localhost:8000/metrics` (or through the AI container) returns the latest
training metrics recorded by the registry: precision, recall, false-positive rate, decision
threshold and contamination for the anomaly model; precision/recall/FPR for project risk;
error metrics for regression models. These are measured on **synthetic holdout data** and
are not estimates of real-world accuracy or fairness.

The test suite (`ai-service/tests/test_engine.py`, 9 tests) verifies health, model
listing, deterministic anomaly output, duplicate detection, forecast shape, procurement
and project-risk responses, summariser output and input validation (400 for empty input).

## Limitations

- **Synthetic data**: distributions are hand-designed and cannot represent real agency
  behaviour; metrics do not transfer to production without revalidation.
- **Single-amount anomaly feature**: the Isolation Forest uses amount only; the robust
  z-score adds category context but no seasonality, vendor history or text features.
- **No causality**: signals indicate unusual patterns, not misconduct. Legitimate large
  purchases, emergencies or data-entry errors can trigger them.
- **Label bias**: synthetic labels encode assumed relationships; the project-risk model
  learns those assumptions, not observed outcomes.
- **Calibration**: scores are heuristic blends, not calibrated probabilities. Do not use
  them as thresholds for automatic sanctions.
- **Currency**: no FX normalisation; mixed currencies would distort aggregation.
- **Summariser**: template-based, so it cannot invent facts beyond supplied metrics, but it
  also cannot explain nuances the metrics omit.

## Governance recommendations

1. Human review is mandatory; decisions are recorded with reviewer identity and comments.
2. Re-validate models on representative, authorised data before operational use.
3. Monitor drift, alert volume and false-positive rates; review thresholds with auditors.
4. Keep model versions and metrics alongside every generated alert for traceability.
5. Publish methodology and limitations for transparency; never present signals as findings.
