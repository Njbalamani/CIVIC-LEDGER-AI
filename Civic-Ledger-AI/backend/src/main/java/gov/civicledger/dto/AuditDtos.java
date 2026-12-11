package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditCaseView(Long id, String caseNumber, String title, Long departmentId,
                                String departmentName, String status, LocalDate openedDate,
                                LocalDate closedDate, String leadAuditor, String summary,
                                long findingCount, Instant createdAt) {
    }

    public record CreateAuditCaseRequest(@NotBlank String caseNumber, @NotBlank String title,
                                          Long departmentId, @NotBlank String leadAuditor,
                                          LocalDate openedDate, String summary) {
    }

    public record AuditFindingView(Long id, Long auditCaseId, String findingType, String severity,
                                   String description, String recommendation, String status,
                                   BigDecimal amountAtRisk, LocalDate createdDate) {
    }

    public record CreateFindingRequest(@NotBlank String findingType,
                                       @NotNull DomainEnums.FindingSeverity severity,
                                       String description, String recommendation,
                                       @DecimalMin("0.0") BigDecimal amountAtRisk) {
    }

    public record AuditCaseDetail(AuditCaseView auditCase, List<AuditFindingView> findings,
                                  List<AuditLogView> history) {
    }

    public record AuditLogView(Long id, String actor, String action, String entityType,
                               String entityId, String details, String ipAddress, Instant createdAt) {
    }
}
