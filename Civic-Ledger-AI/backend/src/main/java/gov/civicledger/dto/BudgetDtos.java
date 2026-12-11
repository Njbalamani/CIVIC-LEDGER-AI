package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class BudgetDtos {

    private BudgetDtos() {
    }

    public record DepartmentView(Long id, String code, String name, String description,
                                 String contactEmail, boolean active) {
    }

    public record CreateDepartmentRequest(@NotBlank String code, @NotBlank String name,
                                          String description, String contactEmail) {
    }

    public record FiscalYearView(Long id, Integer year, String name, LocalDate startDate,
                                 LocalDate endDate, DomainEnums.FiscalYearStatus status) {
    }

    public record CreateFiscalYearRequest(@NotNull Integer year, @NotBlank String name,
                                          @NotNull LocalDate startDate, @NotNull LocalDate endDate) {
    }

    public record AllocationView(Long id, String programName, String category,
                                 BigDecimal allocatedAmount, String description) {
    }

    public record CreateAllocationRequest(@NotBlank String programName,
                                          @NotNull DomainEnums.SpendingCategory category,
                                          @NotNull @DecimalMin("0.0") BigDecimal allocatedAmount,
                                          String description) {
    }

    public record RevisionView(Long id, Integer revisionNumber, BigDecimal previousAmount,
                               BigDecimal newAmount, String reason, String status,
                               String requestedBy, String approvedBy, Instant createdAt, Instant decidedAt) {
    }

    public record RevisionRequest(@NotNull @DecimalMin("0.0") BigDecimal newAmount, @NotBlank String reason) {
    }

    public record BudgetView(Long id, Long fiscalYearId, Integer fiscalYearYear,
                             Long departmentId, String departmentName, String title,
                             String status, BigDecimal totalAmount, BigDecimal allocatedAmount,
                             BigDecimal spentAmount, BigDecimal utilizationPercent, Integer version,
                             String notes, String createdBy, String approvedBy, Instant approvedAt,
                             Instant updatedAt, List<AllocationView> allocations) {
    }

    public record CreateBudgetRequest(@NotNull Long fiscalYearId, @NotNull Long departmentId,
                                      @NotBlank String title,
                                      @NotNull @DecimalMin("0.0") BigDecimal totalAmount,
                                      String notes) {
    }
}
