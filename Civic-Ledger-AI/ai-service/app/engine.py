"""Explainable financial analysis engine.

All models are trained on SYNTHETIC data generated deterministically in this
service. Outputs are review signals only and must never be treated as proof of
wrongdoing or as official government findings.
"""

from __future__ import annotations

import math
import time
from datetime import date, datetime
from typing import Any, Dict, List, Optional, Tuple

import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest
from sklearn.linear_model import LinearRegression, LogisticRegression
from sklearn.metrics import precision_score, recall_score
from sklearn.model_selection import train_test_split

from .registry import ModelRegistry

DISCLAIMER = (
    "Automated review signal generated from synthetic-trained models. "
    "This is not proof of fraud or wrongdoing and must be reviewed by a human."
)


def _clamp(value: float, low: float = 0.0, high: float = 1.0) -> float:
    return max(low, min(high, value))


def _f(value: Any, default: float = 0.0) -> float:
    try:
        if value is None:
            return default
        return float(value)
    except (TypeError, ValueError):
        return default


def _next_month(label: str, offset: int) -> str:
    try:
        year, month = label.split("-")
        total = int(year) * 12 + (int(month) - 1) + offset
        return f"{total // 12:04d}-{total % 12 + 1:02d}"
    except Exception:
        return label


class FinancialAIEngine:
    def __init__(self, registry: ModelRegistry) -> None:
        self.registry = registry
        self.iso_model: Optional[IsolationForest] = None
        self.iso_threshold: float = 0.0
        self.project_model: Optional[LogisticRegression] = None
        self._train()

    # ------------------------------------------------------------------ training

    def _train(self) -> None:
        rng = np.random.default_rng(42)

        # 1. Expenditure anomaly model (IsolationForest on synthetic amounts)
        normal_amounts = rng.lognormal(mean=math.log(120_000), sigma=0.85, size=1800)
        features = np.log1p(normal_amounts).reshape(-1, 1)
        isolation = IsolationForest(n_estimators=140, contamination=0.02, random_state=42)
        isolation.fit(features)
        train_scores = -isolation.decision_function(features)
        threshold = float(np.quantile(train_scores, 0.99))

        eval_normal = rng.lognormal(mean=math.log(120_000), sigma=0.85, size=600)
        eval_anom = rng.lognormal(mean=math.log(120_000 * 7), sigma=0.45, size=40)
        eval_amounts = np.concatenate([eval_normal, eval_anom])
        eval_features = np.log1p(eval_amounts).reshape(-1, 1)
        eval_scores = -isolation.decision_function(eval_features)
        eval_pred = (eval_scores > threshold).astype(int)
        eval_true = np.concatenate([np.zeros(len(eval_normal)), np.ones(len(eval_anom))]).astype(int)
        precision = float(precision_score(eval_true, eval_pred, zero_division=0))
        recall = float(recall_score(eval_true, eval_pred, zero_division=0))
        false_positive_rate = float(eval_pred[eval_true == 0].mean()) if (eval_true == 0).any() else 0.0

        self.iso_model = isolation
        self.iso_threshold = threshold
        self.registry.register({
            "model_name": "expenditure-anomaly",
            "model_version": "isoforest-robustz-v1.2.0",
            "status": "active",
            "description": "Isolation Forest blended with robust z-scores to surface unusual expenditure amounts.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "synthetic-normal-expenditure-v1 (n=1800); synthetic labelled test (n=640)",
            "synthetic_training_data": True,
            "metrics": {
                "precision": round(precision, 4),
                "recall": round(recall, 4),
                "false_positive_rate": round(false_positive_rate, 4),
                "decision_threshold": round(threshold, 6),
                "contamination": 0.02,
            },
        })

        # 2. Project cost-overrun risk (LogisticRegression on synthetic features)
        n = 1600
        cost_ratio = rng.uniform(0.35, 1.65, n)
        progress = rng.uniform(0.0, 1.0, n)
        milestone_delay = rng.uniform(0.0, 1.0, n)
        slip = rng.uniform(0.0, 1.0, n)
        latent = (-2.6 + 3.1 * cost_ratio + 2.2 * milestone_delay
                  + 1.8 * slip - 1.1 * progress + rng.normal(0, 0.6, n))
        probability = 1.0 / (1.0 + np.exp(-latent))
        labels = (rng.random(n) < probability).astype(int)
        x = np.column_stack([cost_ratio, progress, milestone_delay, slip])
        x_train, x_test, y_train, y_test = train_test_split(x, labels, test_size=0.25, random_state=42)
        model = LogisticRegression(max_iter=400, random_state=42)
        model.fit(x_train, y_train)
        pred = model.predict(x_test)
        p_precision = float(precision_score(y_test, pred, zero_division=0))
        p_recall = float(recall_score(y_test, pred, zero_division=0))
        p_fpr = float(pred[y_test == 0].mean()) if (y_test == 0).any() else 0.0
        self.project_model = model
        self.registry.register({
            "model_name": "project-cost-risk",
            "model_version": "logreg-project-risk-v1.1.0",
            "status": "active",
            "description": "Estimates the probability of project cost overrun from cost, schedule and milestone features.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "synthetic-project-risk-v1 (n=1600; 75/25 train-test split)",
            "synthetic_training_data": True,
            "metrics": {
                "precision": round(p_precision, 4),
                "recall": round(p_recall, 4),
                "false_positive_rate": round(p_fpr, 4),
                "sample_size": n,
            },
        })

        # 3. Budget forecast (LinearRegression evaluated on a synthetic holdout)
        series = rng.normal(loc=1_000_000, scale=120_000, size=18).cumsum()
        x_idx = np.arange(len(series)).reshape(-1, 1)
        split = 12
        forecaster = LinearRegression().fit(x_idx[:split], series[:split])
        predicted = forecaster.predict(x_idx[split:])
        mae = float(np.mean(np.abs(predicted - series[split:])))
        denom = float(np.sum((series[split:] - series[split:].mean()) ** 2))
        r2 = 1.0 - float(np.sum((series[split:] - predicted) ** 2)) / denom if denom > 0 else 0.0
        self.registry.register({
            "model_name": "budget-forecast",
            "model_version": "ols-budget-v1.1.0",
            "status": "active",
            "description": "Ordinary least squares trend forecast of monthly expenditure.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "synthetic-monthly-series-v1 (holdout MAE evaluation)",
            "synthetic_training_data": True,
            "metrics": {"mae": round(mae, 2), "r2_holdout": round(r2, 4)},
        })

        # 4. Rule-based models (no fitting)
        self.registry.register({
            "model_name": "procurement-pattern",
            "model_version": "rules-procurement-v1.0.0",
            "status": "active",
            "description": "Transparent rule set for competition, cost-overrun and direct-award signals.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "rule-based; no training dataset",
            "synthetic_training_data": False,
            "metrics": {},
        })
        self.registry.register({
            "model_name": "duplicate-payment",
            "model_version": "rules-duplicate-v1.0.0",
            "status": "active",
            "description": "Detects repeated invoice references and identical amounts paid close together.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "rule-based; no training dataset",
            "synthetic_training_data": False,
            "metrics": {},
        })
        self.registry.register({
            "model_name": "financial-summarizer",
            "model_version": "template-summarizer-v1.0.0",
            "status": "active",
            "description": "Deterministic template summariser over supplied aggregates; no generative model.",
            "trained_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "dataset_reference": "not applicable",
            "synthetic_training_data": False,
            "metrics": {},
        })

    # ------------------------------------------------------------------ helpers

    @staticmethod
    def _robust_z(value: float, values: List[float]) -> float:
        if len(values) < 3:
            return 0.0
        arr = np.asarray(values, dtype=float)
        median = float(np.median(arr))
        mad = float(np.median(np.abs(arr - median)))
        if mad > 0:
            return float(0.6745 * (value - median) / mad)
        std = float(np.std(arr))
        if std > 0:
            return float((value - median) / std)
        return 0.0

    def _severity(self, score: float) -> str:
        if score >= 0.9:
            return "CRITICAL"
        if score >= 0.75:
            return "HIGH"
        if score >= 0.6:
            return "MEDIUM"
        if score >= 0.4:
            return "LOW"
        return "INFO"

    @staticmethod
    def _dedupe(alerts: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        seen = set()
        result = []
        for alert in alerts:
            key = (alert.get("alert_type"), alert.get("expenditure_id"), alert.get("vendor_id"),
                   alert.get("explanation", "")[:60])
            if key in seen:
                continue
            seen.add(key)
            result.append(alert)
        return result

    # ------------------------------------------------------------------ duplicates

    def _duplicate_alerts(self, records: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        alerts: List[Dict[str, Any]] = []
        invoice_groups: Dict[Tuple[Any, str], List[Dict[str, Any]]] = {}
        amount_groups: Dict[Tuple[Any, float], List[Dict[str, Any]]] = {}

        for rec in records:
            vendor = rec.get("vendor_id")
            invoice = rec.get("invoice_reference") or rec.get("invoice_number")
            if invoice:
                invoice_groups.setdefault((vendor, str(invoice).strip().lower()), []).append(rec)
            amount = round(_f(rec.get("amount")), 2)
            if amount > 0 and vendor is not None:
                amount_groups.setdefault((vendor, amount), []).append(rec)

        for (vendor, invoice), group in invoice_groups.items():
            if len(group) < 2:
                continue
            first = group[0]
            total = sum(_f(g.get("amount")) for g in group)
            alerts.append({
                "alert_type": "DUPLICATE_PAYMENT",
                "severity": "HIGH" if total > 100_000 else "MEDIUM",
                "score": 0.88,
                "expenditure_id": first.get("id"),
                "vendor_id": vendor,
                "explanation": (
                    f"Invoice reference '{invoice}' appears on {len(group)} records for the same vendor, "
                    f"totalling {total:,.2f}. Repeated references should be verified against the source documents."
                ),
                "factors": [
                    {"factor": "Repeated invoice reference", "value": invoice,
                     "contribution": 0.6, "detail": f"{len(group)} matching records"},
                    {"factor": "Combined amount", "value": round(total, 2), "contribution": 0.28},
                ],
            })

        for (vendor, amount), group in amount_groups.items():
            if len(group) < 2:
                continue
            dates = []
            for rec in group:
                raw = rec.get("expenditure_date") or rec.get("payment_date")
                if raw:
                    try:
                        dates.append(datetime.fromisoformat(str(raw)[:10]).date())
                    except ValueError:
                        pass
            if len(dates) < 2:
                continue
            dates.sort()
            close = any((dates[i + 1] - dates[i]).days <= 3 for i in range(len(dates) - 1))
            invoices = {str(g.get("invoice_reference") or g.get("invoice_number") or "") for g in group}
            if close and len(invoices) > 1:
                first = group[0]
                alerts.append({
                    "alert_type": "DUPLICATE_PAYMENT",
                    "severity": "MEDIUM",
                    "score": 0.72,
                    "expenditure_id": first.get("id"),
                    "vendor_id": vendor,
                    "explanation": (
                        f"The same amount ({amount:,.2f}) was recorded {len(group)} times for this vendor "
                        f"within a short date window under different invoice references. Review for split or "
                        f"duplicate payments."
                    ),
                    "factors": [
                        {"factor": "Identical amount", "value": amount, "contribution": 0.4},
                        {"factor": "Close payment dates", "value": f"{len(group)} records",
                         "contribution": 0.32},
                    ],
                })
        return alerts

    # ------------------------------------------------------------------ anomalies

    def detect_anomalies(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        records = payload.get("records") or []
        budget_context = payload.get("budget_context") or []
        if not records:
            return {"model_version": "isoforest-robustz-v1.2.0", "alerts": [], "summary": {
                "records_analyzed": 0, "alerts_total": 0}, "disclaimer": DISCLAIMER}

        amounts = [_f(r.get("amount")) for r in records]
        df = pd.DataFrame(records)

        category_values: Dict[str, List[float]] = {}
        for rec in records:
            category_values.setdefault(str(rec.get("category", "OTHER")), []).append(_f(rec.get("amount")))

        vendor_totals: Dict[Any, float] = {}
        vendor_counts: Dict[Any, int] = {}
        vendor_names: Dict[Any, str] = {}
        for rec in records:
            vendor = rec.get("vendor_id")
            if vendor is None:
                continue
            vendor_totals[vendor] = vendor_totals.get(vendor, 0.0) + _f(rec.get("amount"))
            vendor_counts[vendor] = vendor_counts.get(vendor, 0) + 1
            vendor_names[vendor] = rec.get("vendor_name") or str(vendor)

        overall_total = sum(amounts) or 1.0
        alerts: List[Dict[str, Any]] = []

        if self.iso_model is not None:
            for rec in records:
                amount = _f(rec.get("amount"))
                if amount <= 0:
                    continue
                category = str(rec.get("category", "OTHER"))
                peers = category_values.get(category, amounts)
                z = self._robust_z(amount, peers if len(peers) >= 4 else amounts)
                iso_score = float(-self.iso_model.decision_function(
                    np.log1p(np.asarray([amount])).reshape(-1, 1))[0])
                iso_flag = iso_score > self.iso_threshold
                median = float(np.median(peers)) if peers else 0.0
                ratio = amount / median if median > 0 else 0.0

                z_norm = _clamp(abs(z) / 6.0)
                iso_norm = 0.0
                if iso_flag:
                    iso_norm = _clamp(0.6 + (iso_score - self.iso_threshold) /
                                      (abs(self.iso_threshold) + 1e-9) * 0.2)
                composite = max(z_norm if abs(z) >= 3.0 else 0.0, iso_norm)

                if composite < 0.6 and not iso_flag:
                    continue

                vendor_id = rec.get("vendor_id")
                share = vendor_totals.get(vendor_id, 0.0) / overall_total if vendor_id else 0.0
                factors = [
                    {"factor": "Robust z-score", "value": round(z, 3),
                     "contribution": round(min(0.45, abs(z) / 12), 3)},
                    {"factor": "Amount vs category median", "value": round(ratio, 3),
                     "contribution": round(min(0.3, ratio / 10), 3)},
                    {"factor": "Isolation Forest score", "value": round(iso_score, 4),
                     "contribution": round(iso_norm * 0.25, 3)},
                    {"factor": "Vendor share of analysed spend", "value": round(share, 4),
                     "contribution": round(min(0.15, share / 2), 3)},
                ]
                alerts.append({
                    "alert_type": "UNUSUAL_SPENDING",
                    "severity": self._severity(composite),
                    "score": round(composite, 4),
                    "expenditure_id": rec.get("id"),
                    "vendor_id": vendor_id,
                    "explanation": (
                        f"Expenditure of {amount:,.2f} in category {category} is {ratio:.1f}x the category "
                        f"median with a robust z-score of {z:.2f}. The synthetic-trained Isolation Forest score "
                        f"is {iso_score:.4f} against a threshold of {self.iso_threshold:.4f}. "
                        f"This is a review signal, not proof of wrongdoing."
                    ),
                    "factors": factors,
                })

        # Vendor concentration
        if vendor_totals:
            ranked = sorted(vendor_totals.items(), key=lambda kv: kv[1], reverse=True)
            for vendor_id, total in ranked[:3]:
                share = total / overall_total
                if share >= 0.2 and vendor_counts.get(vendor_id, 0) >= 3:
                    score = _clamp(share * 1.8)
                    alerts.append({
                        "alert_type": "VENDOR_ANOMALY",
                        "severity": self._severity(score),
                        "score": round(score, 4),
                        "expenditure_id": None,
                        "vendor_id": vendor_id,
                        "explanation": (
                            f"Vendor {vendor_names.get(vendor_id)} accounts for {share:.1%} of analysed "
                            f"expenditure across {vendor_counts.get(vendor_id)} payments. Concentration above "
                            f"20% is flagged for review; it may be legitimate."
                        ),
                        "factors": [
                            {"factor": "Share of total spend", "value": round(share, 4),
                             "contribution": round(min(0.6, share), 3)},
                            {"factor": "Transaction count", "value": vendor_counts.get(vendor_id),
                             "contribution": 0.2},
                        ],
                    })

        # Budget deviation
        dept_spend: Dict[Any, float] = {}
        largest_by_dept: Dict[Any, Dict[str, Any]] = {}
        for rec in records:
            dept = rec.get("department_id")
            if dept is None:
                continue
            dept_spend[dept] = dept_spend.get(dept, 0.0) + _f(rec.get("amount"))
            if dept not in largest_by_dept or _f(rec.get("amount")) > _f(largest_by_dept[dept].get("amount")):
                largest_by_dept[dept] = rec
        for ctx in budget_context:
            dept = ctx.get("department_id")
            budget = _f(ctx.get("budget"))
            if dept is None or budget <= 0:
                continue
            spent = dept_spend.get(dept, 0.0)
            utilization = spent / budget
            if utilization <= 1.0:
                continue
            score = _clamp(0.6 + (utilization - 1.0))
            rec = largest_by_dept.get(dept, {})
            alerts.append({
                "alert_type": "BUDGET_DEVIATION",
                "severity": "HIGH" if utilization >= 1.1 else "MEDIUM",
                "score": round(score, 4),
                "expenditure_id": rec.get("id"),
                "vendor_id": rec.get("vendor_id"),
                "explanation": (
                    f"Department {ctx.get('department_name', dept)} has recorded expenditure of "
                    f"{spent:,.2f} against an approved budget of {budget:,.2f} "
                    f"({utilization * 100:.1f}% utilisation). This exceeds the approved allocation and "
                    f"requires review of the authorisation trail."
                ),
                "factors": [
                    {"factor": "Budget utilisation", "value": round(utilization, 4),
                     "contribution": round(min(0.6, utilization - 1.0), 3)},
                    {"factor": "Overspend amount", "value": round(spent - budget, 2),
                     "contribution": 0.25},
                ],
            })

        alerts.extend(self._duplicate_alerts(records))
        alerts = self._dedupe(alerts)
        alerts.sort(key=lambda a: a.get("score", 0), reverse=True)
        alerts = alerts[:40]

        by_type: Dict[str, int] = {}
        for alert in alerts:
            by_type[alert["alert_type"]] = by_type.get(alert["alert_type"], 0) + 1

        return {
            "model_version": "isoforest-robustz-v1.2.0",
            "alerts": alerts,
            "summary": {
                "records_analyzed": len(records),
                "alerts_total": len(alerts),
                "alerts_by_type": by_type,
                "isolation_threshold": round(self.iso_threshold, 6),
            },
            "disclaimer": DISCLAIMER,
            "synthetic_training_data": True,
        }

    def detect_duplicates(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        records = payload.get("records") or []
        alerts = self._dedupe(self._duplicate_alerts(records))
        return {
            "model_version": "rules-duplicate-v1.0.0",
            "alerts": alerts,
            "summary": {"records_analyzed": len(records), "duplicates_found": len(alerts)},
            "disclaimer": DISCLAIMER,
        }

    # ------------------------------------------------------------------ forecast

    def forecast(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        monthly = payload.get("monthly") or []
        points_in: List[Tuple[str, float]] = []
        for item in monthly:
            label = str(item.get("month"))
            points_in.append((label, _f(item.get("amount"))))
        points_in.sort(key=lambda p: p[0])
        if not points_in:
            raise ValueError("No monthly data supplied for forecasting")

        labels = [p[0] for p in points_in]
        values = np.asarray([p[1] for p in points_in], dtype=float)
        if len(values) >= 2:
            x_idx = np.arange(len(values)).reshape(-1, 1)
            model = LinearRegression().fit(x_idx, values)
            remaining = max(0, 12 - len(values))
            future_x = np.arange(len(values), len(values) + remaining).reshape(-1, 1)
            future = np.maximum(0.0, model.predict(future_x)) if remaining else np.array([])
        else:
            remaining = max(0, 12 - len(values))
            future = np.repeat(values[-1], remaining)
        projected = float(values.sum() + future.sum())

        points: List[Dict[str, Any]] = []
        for label, value in points_in:
            points.append({"month": label, "actual": round(float(value), 2), "forecast": None})
        for i, value in enumerate(future):
            points.append({
                "month": _next_month(labels[-1], i + 1),
                "actual": None,
                "forecast": round(float(value), 2),
            })

        budget_total = _f(payload.get("budget_total"))
        explanation = (
            f"Projected year-end expenditure of {projected:,.2f} is derived from an ordinary least squares "
            f"trend fitted on {len(values)} months of recorded data"
        )
        if budget_total > 0:
            explanation += f", against an approved budget of {budget_total:,.2f}."
            if projected > budget_total:
                explanation += " The projection exceeds the approved budget and should be reviewed."
            else:
                explanation += " The projection currently sits within the approved budget."
        else:
            explanation += "."
        explanation += " Forecasts are estimates, not commitments."

        return {
            "model_version": "ols-budget-v1.1.0",
            "points": points,
            "projected_year_end": round(projected, 2),
            "explanation": explanation,
            "synthetic_training_data": True,
            "evaluation_note": "Forecast method evaluated on a synthetic monthly holdout series; indicative only.",
        }

    # ------------------------------------------------------------------ procurement

    def procurement_analysis(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        records = payload.get("records") or []
        findings: List[Dict[str, Any]] = []
        for rec in records:
            estimated = _f(rec.get("estimated_amount"))
            awarded = rec.get("awarded_amount")
            awarded_f = _f(awarded) if awarded is not None else 0.0
            bid_count = int(_f(rec.get("bid_count")))
            status = str(rec.get("status", ""))
            ptype = str(rec.get("type", ""))
            flags: List[Dict[str, Any]] = []
            score = 0.0

            awarded_states = status in {"AWARDED", "CONTRACTED", "IN_PROGRESS", "COMPLETED"}
            if awarded_states and bid_count == 0:
                flags.append({"flag": "NO_BIDS_RECORDED", "detail": "Award recorded with no bids captured."})
                score = max(score, 0.85)
            elif awarded_states and bid_count == 1:
                flags.append({"flag": "SINGLE_BID", "detail": "Only one bid recorded for an awarded procurement."})
                score = max(score, 0.7)
            elif 0 < bid_count < 3 and awarded_states:
                flags.append({"flag": "LIMITED_COMPETITION", "detail": f"Only {bid_count} bids recorded."})
                score = max(score, 0.55)

            if ptype == "DIRECT_AWARD":
                flags.append({"flag": "DIRECT_AWARD", "detail": "Procurement used a direct award method."})
                score = max(score, 0.6)

            if awarded_f > 0 and estimated > 0:
                overrun = awarded_f / estimated - 1.0
                if overrun > 0.05:
                    flags.append({"flag": "COST_OVERRUN",
                                  "detail": f"Awarded value is {overrun * 100:.1f}% above estimate."})
                    score = max(score, _clamp(0.5 + overrun))

            if flags:
                findings.append({
                    "procurement_id": rec.get("id"),
                    "title": rec.get("title"),
                    "risk_score": round(_clamp(score), 4),
                    "risk_level": self._severity(_clamp(score)),
                    "flags": flags,
                    "explanation": (
                        f"{len(flags)} procurement pattern signal(s) detected for "
                        f"'{rec.get('title')}'. Flags: {', '.join(f['flag'] for f in flags)}. "
                        f"These are review signals, not findings of impropriety."
                    ),
                })

        findings.sort(key=lambda f: f["risk_score"], reverse=True)
        if records:
            df = pd.DataFrame(records)
            awarded_total = float(pd.to_numeric(df.get("awarded_amount"), errors="coerce").fillna(0).sum())
            estimated_total = float(pd.to_numeric(df.get("estimated_amount"), errors="coerce").fillna(0).sum())
            competition = float(pd.to_numeric(df.get("bid_count"), errors="coerce").fillna(0).mean())
        else:
            awarded_total = estimated_total = competition = 0.0
        return {
            "model_version": "rules-procurement-v1.0.0",
            "findings": findings,
            "summary": {
                "records_analyzed": len(records),
                "flagged": len(findings),
                "awarded_total": round(awarded_total, 2),
                "estimated_total": round(estimated_total, 2),
                "average_bids_per_procurement": round(competition, 2),
            },
            "disclaimer": DISCLAIMER,
        }

    # ------------------------------------------------------------------ project risk

    def project_risk(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        if self.project_model is None:
            raise RuntimeError("Project model unavailable")
        approved = max(1.0, _f(payload.get("approved_budget")))
        current = _f(payload.get("current_expenditure"))
        progress = _f(payload.get("progress_percent")) / 100.0
        status = str(payload.get("status") or "")
        milestones = payload.get("milestones") or []
        delayed = sum(1 for m in milestones if str(m.get("status")) in {"DELAYED", "CANCELLED"})
        milestone_delay = delayed / len(milestones) if milestones else 0.0

        slip_days = 0
        planned_end = payload.get("planned_end")
        if planned_end and status not in {"COMPLETED", "CANCELLED"}:
            try:
                end_date = datetime.fromisoformat(str(planned_end)[:10]).date()
                slip_days = max(0, (date.today() - end_date).days)
            except ValueError:
                slip_days = 0
        slip_norm = min(1.0, slip_days / 365.0)

        cost_ratio = current / approved
        features = np.asarray([[cost_ratio, progress, milestone_delay, slip_norm]])
        probability = float(self.project_model.predict_proba(features)[0][1])
        level = self._severity(probability)

        coefs = self.project_model.coef_[0]
        names = ["Cost ratio", "Progress", "Milestone delay ratio", "Schedule slip (normalised)"]
        factors = []
        for name, coef, value in zip(names, coefs, features[0]):
            factors.append({
                "factor": name,
                "value": round(float(value), 4),
                "weight": round(float(coef), 4),
                "impact": round(float(coef * value), 4),
            })

        return {
            "project_id": payload.get("project_id"),
            "risk_probability": round(probability, 4),
            "risk_level": level,
            "model_version": "logreg-project-risk-v1.1.0",
            "factors": factors,
            "summary": {
                "cost_ratio": round(cost_ratio, 4),
                "progress_percent": round(progress * 100, 2),
                "schedule_slip_days": slip_days,
                "milestone_delay_ratio": round(milestone_delay, 4),
            },
            "explanation": (
                f"Estimated cost-overrun risk probability is {probability:.1%} ({level}). "
                f"Spend stands at {cost_ratio * 100:.1f}% of approved budget while reported progress is "
                f"{progress * 100:.1f}%. Schedule slip is {slip_days} day(s) and {delayed} milestone(s) are "
                f"delayed or cancelled. This is a planning signal, not a finding."
            ),
            "synthetic_training_data": True,
            "disclaimer": DISCLAIMER,
        }

    # ------------------------------------------------------------------ summarizer

    def summarize(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        fy = payload.get("fiscal_year")
        budget = _f(payload.get("total_budget"))
        spent = _f(payload.get("total_expenditure"))
        utilization = _f(payload.get("utilization_percent"))
        open_alerts = int(_f(payload.get("open_alerts")))
        critical = int(_f(payload.get("critical_alerts")))

        categories = payload.get("category_spending") or []
        top_category = None
        if categories:
            top_category = max(categories, key=lambda c: _f(c.get("amount")))
        departments = payload.get("department_spending") or []
        top_dept = None
        if departments:
            top_dept = max(departments, key=lambda d: _f(d.get("spent") or d.get("amount")))

        highlights = [
            f"Recorded expenditure of {spent:,.2f} against a budget of {budget:,.2f} ({utilization:.1f}% utilisation).",
            f"{open_alerts} open anomaly alert(s), of which {critical} are critical.",
        ]
        if top_category:
            highlights.append(
                f"Largest spending category: {top_category.get('category')} at {_f(top_category.get('amount')):,.2f}.")
        if top_dept:
            highlights.append(
                f"Highest departmental spend: {top_dept.get('departmentName')} at "
                f"{_f(top_dept.get('spent') or top_dept.get('amount')):,.2f}.")

        summary = " ".join(highlights)
        return {
            "model_version": "template-summarizer-v1.0.0",
            "fiscal_year": fy,
            "summary": summary,
            "highlights": highlights,
            "disclaimer": (
                "Generated by a deterministic template from supplied aggregates. "
                "Not an official statement and not generated by a language model."
            ),
        }
