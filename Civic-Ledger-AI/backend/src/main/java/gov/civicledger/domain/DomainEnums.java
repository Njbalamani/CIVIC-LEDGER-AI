package gov.civicledger.domain;

/**
 * Central registry of domain enumerations. Kept in one type to avoid a large
 * number of single-constant files while retaining compile-time type safety.
 */
public final class DomainEnums {

    private DomainEnums() {
    }

    public enum Role {
        FINANCE_ADMIN,
        DEPARTMENT_OFFICER,
        PROCUREMENT_OFFICER,
        AUDITOR,
        PUBLIC
    }

    public enum FiscalYearStatus {
        DRAFT, OPEN, CLOSED, ARCHIVED
    }

    public enum BudgetStatus {
        DRAFT, PENDING_APPROVAL, APPROVED, REVISED, REJECTED, CLOSED
    }

    public enum RevisionStatus {
        PENDING, APPROVED, REJECTED
    }

    public enum VendorCategory {
        GOODS, WORKS, CONSULTING, SERVICES, IT, HEALTH, EDUCATION, OTHER
    }

    public enum ProcurementType {
        OPEN_TENDER, RESTRICTED_TENDER, REQUEST_FOR_QUOTATION, DIRECT_AWARD, FRAMEWORK
    }

    public enum ProcurementStatus {
        PLANNED, TENDERING, EVALUATION, AWARDED, CONTRACTED, IN_PROGRESS, COMPLETED, CANCELLED
    }

    public enum TenderStatus {
        DRAFT, PUBLISHED, CLOSED, EVALUATED, AWARDED, CANCELLED
    }

    public enum BidStatus {
        SUBMITTED, UNDER_EVALUATION, TECHNICALLY_QUALIFIED, DISQUALIFIED, AWARDED, REJECTED
    }

    public enum ContractStatus {
        DRAFT, ACTIVE, SUSPENDED, COMPLETED, TERMINATED
    }

    public enum PaymentStatus {
        PENDING, PROCESSING, PAID, FAILED, REVERSED
    }

    public enum ExpenditureStatus {
        PLANNED, COMMITTED, PAID, REVERSED
    }

    public enum SpendingCategory {
        PERSONNEL, OPERATIONS, CAPITAL, INFRASTRUCTURE, HEALTHCARE, EDUCATION,
        DEFENCE, SOCIAL_WELFARE, DEBT_SERVICE, GRANTS, ICT, OTHER
    }

    public enum ProjectStatus {
        PLANNED, IN_PROGRESS, DELAYED, ON_HOLD, COMPLETED, CANCELLED
    }

    public enum MilestoneStatus {
        PENDING, IN_PROGRESS, COMPLETED, DELAYED, CANCELLED
    }

    public enum AuditCaseStatus {
        OPEN, IN_PROGRESS, PENDING_RESPONSE, CLOSED, ESCALATED
    }

    public enum FindingSeverity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum FindingStatus {
        OPEN, UNDER_REVIEW, REMEDIATION, RESOLVED, WAIVED
    }

    public enum AlertType {
        UNUSUAL_SPENDING, DUPLICATE_PAYMENT, VENDOR_ANOMALY, BUDGET_DEVIATION, PROCUREMENT_PATTERN
    }

    public enum AlertSeverity {
        INFO, LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum AlertStatus {
        OPEN, UNDER_REVIEW, CONFIRMED, DISMISSED, RESOLVED
    }

    public enum ReviewDecisionType {
        INVESTIGATE, CONFIRM_CONCERN, DISMISS_FALSE_POSITIVE, REQUEST_INFORMATION, RESOLVE
    }

    public enum ReportType {
        BUDGET_SUMMARY, EXPENDITURE_SUMMARY, PROCUREMENT_SUMMARY, PROJECT_STATUS, AUDIT_SUMMARY, ANNUAL_REPORT
    }
}
