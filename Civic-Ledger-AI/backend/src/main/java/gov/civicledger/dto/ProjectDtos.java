package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProjectDtos {

    private ProjectDtos() {
    }

    public record ProjectView(Long id, String code, String name, Long departmentId, String departmentName,
                              String description, String status, LocalDate plannedStart, LocalDate plannedEnd,
                              LocalDate actualStart, LocalDate actualEnd, BigDecimal approvedBudget,
                              BigDecimal currentExpenditure, BigDecimal budgetVariance,
                              BigDecimal utilizationPercent, String location, BigDecimal progressPercent,
                              boolean publicVisible, Instant createdAt) {
    }

    public record CreateProjectRequest(@NotBlank String code, @NotBlank String name,
                                       @NotNull Long departmentId, String description,
                                       LocalDate plannedStart, LocalDate plannedEnd,
                                       @NotNull @DecimalMin("0.0") BigDecimal approvedBudget,
                                       String location, Boolean publicVisible) {
    }

    public record UpdateProgressRequest(@NotNull @DecimalMin("0.0") BigDecimal progressPercent,
                                        DomainEnums.ProjectStatus status) {
    }

    public record MilestoneView(Long id, Long projectId, String title, LocalDate plannedDate,
                                LocalDate actualDate, String status, BigDecimal budgetAmount,
                                BigDecimal spentAmount, String notes) {
    }

    public record CreateMilestoneRequest(@NotBlank String title, LocalDate plannedDate,
                                         @DecimalMin("0.0") BigDecimal budgetAmount, String notes) {
    }

    public record ProjectDetail(ProjectView project, List<MilestoneView> milestones,
                                List<FinanceDtos.ExpenditureView> expenditures) {
    }
}
