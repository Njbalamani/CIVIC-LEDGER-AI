"""Tests for the CivicLedger AI engine and HTTP surface.

Run with:  python -m pytest -q
"""

import os
import tempfile

import pytest

os.environ.setdefault("AI_MODEL_DIR", tempfile.mkdtemp(prefix="civicledger-ai-test-"))

from fastapi.testclient import TestClient  # noqa: E402

from app.main import app  # noqa: E402


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as test_client:
        yield test_client


def test_health(client):
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_models_registered_with_metrics(client):
    response = client.get("/models")
    assert response.status_code == 200
    models = {m["model_name"]: m for m in response.json()["models"]}
    assert "expenditure-anomaly" in models
    metrics = models["expenditure-anomaly"]["metrics"]
    assert 0.0 <= metrics["precision"] <= 1.0
    assert 0.0 <= metrics["recall"] <= 1.0
    assert 0.0 <= metrics["false_positive_rate"] <= 1.0


def test_detect_anomalies_flags_outlier(client):
    records = [
        {"id": 1, "amount": 120000, "category": "HEALTHCARE", "vendor_id": 1, "vendor_name": "A",
         "department_id": 1, "expenditure_date": "2026-01-15", "invoice_reference": "INV-1"},
        {"id": 2, "amount": 110000, "category": "HEALTHCARE", "vendor_id": 2, "vendor_name": "B",
         "department_id": 1, "expenditure_date": "2026-02-15", "invoice_reference": "INV-2"},
        {"id": 3, "amount": 130000, "category": "HEALTHCARE", "vendor_id": 2, "vendor_name": "B",
         "department_id": 1, "expenditure_date": "2026-03-15", "invoice_reference": "INV-3"},
        {"id": 4, "amount": 125000, "category": "HEALTHCARE", "vendor_id": 1, "vendor_name": "A",
         "department_id": 1, "expenditure_date": "2026-04-15", "invoice_reference": "INV-4"},
        {"id": 5, "amount": 9800000, "category": "HEALTHCARE", "vendor_id": 2, "vendor_name": "B",
         "department_id": 1, "expenditure_date": "2026-05-15", "invoice_reference": "INV-5"},
    ]
    response = client.post("/detect/anomalies", json={"fiscal_year": 2026, "records": records,
                                                      "budget_context": []})
    assert response.status_code == 200
    body = response.json()
    flagged = [a for a in body["alerts"] if a["alert_type"] == "UNUSUAL_SPENDING"]
    assert flagged, body
    assert any(a["expenditure_id"] == 5 for a in flagged)
    assert body["disclaimer"]


def test_detect_duplicates(client):
    records = [
        {"id": 10, "amount": 500000, "vendor_id": 3, "invoice_reference": "DUP-1",
         "expenditure_date": "2026-03-01"},
        {"id": 11, "amount": 500000, "vendor_id": 3, "invoice_reference": "DUP-1",
         "expenditure_date": "2026-03-03"},
    ]
    response = client.post("/detect/duplicates", json={"records": records})
    assert response.status_code == 200
    alerts = response.json()["alerts"]
    assert alerts
    assert alerts[0]["alert_type"] == "DUPLICATE_PAYMENT"


def test_forecast_returns_points(client):
    monthly = [{"month": f"2026-{m:02d}", "amount": 100000 + m * 5000} for m in range(1, 9)]
    response = client.post("/forecast/budget", json={"fiscal_year": 2026, "budget_total": 2000000,
                                                      "monthly": monthly})
    assert response.status_code == 200
    body = response.json()
    assert len(body["points"]) == 12
    assert body["projected_year_end"] > 0
    assert body["model_version"]


def test_procurement_flags_single_bid(client):
    records = [{"id": 1, "title": "Single bid contract", "type": "OPEN_TENDER", "status": "AWARDED",
                "estimated_amount": 100000, "awarded_amount": 100000, "bid_count": 1}]
    response = client.post("/analysis/procurement", json={"records": records})
    assert response.status_code == 200
    findings = response.json()["findings"]
    assert findings
    flags = {f["flag"] for f in findings[0]["flags"]}
    assert "SINGLE_BID" in flags


def test_project_risk_probability_range(client):
    response = client.post("/analysis/project-risk", json={
        "project_id": 1, "approved_budget": 1000000, "current_expenditure": 850000,
        "progress_percent": 40, "status": "IN_PROGRESS", "planned_end": "2026-06-30",
        "milestones": [{"planned_date": "2026-01-01", "status": "DELAYED", "budget_amount": 1000}],
    })
    assert response.status_code == 200
    body = response.json()
    assert 0.0 <= body["risk_probability"] <= 1.0
    assert body["factors"]


def test_summarize_returns_highlights(client):
    response = client.post("/summarize/report", json={
        "fiscal_year": 2026, "total_budget": 1000000, "total_expenditure": 750000,
        "utilization_percent": 75, "open_alerts": 3, "critical_alerts": 1,
        "category_spending": [{"category": "HEALTHCARE", "amount": 400000}],
        "department_spending": [{"departmentName": "Health", "spent": 400000}],
    })
    assert response.status_code == 200
    body = response.json()
    assert body["highlights"]
    assert body["summary"]


def test_inference_history_records_calls(client):
    response = client.get("/history?limit=20")
    assert response.status_code == 200
    assert isinstance(response.json()["history"], list)
