"""Pydantic request/response schemas for the CivicLedger AI service."""

from typing import Any, Dict, List, Optional

from pydantic import BaseModel, Field


class AnomalyRequest(BaseModel):
    fiscal_year: Optional[int] = None
    records: List[Dict[str, Any]] = Field(default_factory=list)
    budget_context: List[Dict[str, Any]] = Field(default_factory=list)


class DuplicateRequest(BaseModel):
    records: List[Dict[str, Any]] = Field(default_factory=list)


class ForecastRequest(BaseModel):
    fiscal_year: Optional[int] = None
    budget_total: Optional[float] = None
    monthly: List[Dict[str, Any]] = Field(default_factory=list)


class ProcurementRequest(BaseModel):
    records: List[Dict[str, Any]] = Field(default_factory=list)


class MilestoneItem(BaseModel):
    planned_date: Optional[str] = None
    status: Optional[str] = None
    budget_amount: Optional[float] = 0.0


class ProjectRiskRequest(BaseModel):
    project_id: Optional[int] = None
    approved_budget: float = 0.0
    current_expenditure: float = 0.0
    progress_percent: float = 0.0
    status: Optional[str] = None
    planned_start: Optional[str] = None
    planned_end: Optional[str] = None
    milestones: List[MilestoneItem] = Field(default_factory=list)


class SummarizeRequest(BaseModel):
    fiscal_year: Optional[int] = None
    total_budget: Optional[float] = 0.0
    total_expenditure: Optional[float] = 0.0
    utilization_percent: Optional[float] = 0.0
    open_alerts: Optional[int] = 0
    critical_alerts: Optional[int] = 0
    department_spending: List[Dict[str, Any]] = Field(default_factory=list)
    category_spending: List[Dict[str, Any]] = Field(default_factory=list)
