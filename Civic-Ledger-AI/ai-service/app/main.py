"""FastAPI application exposing the CivicLedger financial intelligence models."""

from __future__ import annotations

import time
from contextlib import asynccontextmanager
from typing import Any, Dict

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware

from .engine import FinancialAIEngine
from .registry import ModelRegistry
from .schemas import (
    AnomalyRequest,
    DuplicateRequest,
    ForecastRequest,
    ProcurementRequest,
    ProjectRiskRequest,
    SummarizeRequest,
)

SERVICE_VERSION = "1.0.0"


@asynccontextmanager
async def lifespan(app: FastAPI):
    registry = ModelRegistry()
    engine = FinancialAIEngine(registry)
    app.state.registry = registry
    app.state.engine = engine
    yield


app = FastAPI(
    title="CivicLedger AI Service",
    version=SERVICE_VERSION,
    description=(
        "Explainable public-finance analytics. Models are trained on synthetic data; "
        "outputs are review signals, not proof of wrongdoing."
    ),
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)


def registry() -> ModelRegistry:
    return app.state.registry


def engine() -> FinancialAIEngine:
    return app.state.engine


def _record(endpoint: str, model_version: str, inputs: int, outputs: int, started: float) -> None:
    registry().record_inference(endpoint, model_version, inputs, outputs,
                                (time.perf_counter() - started) * 1000.0)


@app.get("/health")
def health() -> Dict[str, Any]:
    return {
        "status": "ok",
        "service": "civicledger-ai",
        "version": SERVICE_VERSION,
        "synthetic_training_data": True,
    }


@app.get("/models")
def models() -> Dict[str, Any]:
    return {"models": registry().models(), "synthetic_training_data": True}


@app.get("/metrics")
def metrics() -> Dict[str, Any]:
    return registry().evaluation_summary()


@app.get("/history")
def history(limit: int = Query(default=50, ge=1, le=500)) -> Dict[str, Any]:
    return {"history": registry().history(limit)}


@app.post("/detect/anomalies")
def detect_anomalies(request: AnomalyRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    try:
        result = engine().detect_anomalies(request.model_dump())
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    _record("/detect/anomalies", result.get("model_version", "unknown"),
            len(request.records), len(result.get("alerts", [])), started)
    return result


@app.post("/detect/duplicates")
def detect_duplicates(request: DuplicateRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    result = engine().detect_duplicates(request.model_dump())
    _record("/detect/duplicates", result.get("model_version", "unknown"),
            len(request.records), len(result.get("alerts", [])), started)
    return result


@app.post("/forecast/budget")
def forecast(request: ForecastRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    try:
        result = engine().forecast(request.model_dump())
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    _record("/forecast/budget", result.get("model_version", "unknown"),
            len(request.monthly), len(result.get("points", [])), started)
    return result


@app.post("/analysis/procurement")
def procurement(request: ProcurementRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    result = engine().procurement_analysis(request.model_dump())
    _record("/analysis/procurement", result.get("model_version", "unknown"),
            len(request.records), len(result.get("findings", [])), started)
    return result


@app.post("/analysis/project-risk")
def project_risk(request: ProjectRiskRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    result = engine().project_risk(request.model_dump())
    _record("/analysis/project-risk", result.get("model_version", "unknown"), 1, 1, started)
    return result


@app.post("/summarize/report")
def summarize(request: SummarizeRequest) -> Dict[str, Any]:
    started = time.perf_counter()
    result = engine().summarize(request.model_dump())
    _record("/summarize/report", result.get("model_version", "unknown"), 1, 1, started)
    return result
