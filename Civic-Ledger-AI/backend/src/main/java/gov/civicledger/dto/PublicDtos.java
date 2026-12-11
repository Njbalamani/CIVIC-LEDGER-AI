package gov.civicledger.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PublicDtos {

    private PublicDtos() {
    }

    public record PublicReportView(Long id, String title, String reportType, String period,
                                   String summary, Instant publishedAt, String publishedBy,
                                   String documentRef) {
    }

    public record PublicTender(String tenderNumber, String title, String departmentName,
                               BigDecimal estimatedValue, LocalDate publishDate,
                               LocalDate closingDate, String status) {
    }

    public record PublicOverview(
            int fiscalYear,
            BigDecimal publishedBudget,
            BigDecimal publishedExpenditure,
            BigDecimal utilizationPercent,
            int departmentCount,
            int projectCount,
            int activeTenders,
            List<AnalyticsDtos.DepartmentSpendRow> departmentSpending,
            List<AnalyticsDtos.CategorySpendRow> categorySpending,
            List<AnalyticsDtos.MonthlySpendRow> monthlyTrend,
            List<ProjectDtos.ProjectView> projects,
            List<PublicReportView> reports,
            String dataNote) {
    }
}
