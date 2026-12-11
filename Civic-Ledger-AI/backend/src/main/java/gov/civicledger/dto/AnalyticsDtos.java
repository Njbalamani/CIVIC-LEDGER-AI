package gov.civicledger.dto;

import java.math.BigDecimal;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record DepartmentSpendRow(Long departmentId, String departmentName,
                                     BigDecimal budget, BigDecimal spent, BigDecimal utilizationPercent) {
    }

    public record CategorySpendRow(String category, BigDecimal amount) {
    }

    public record MonthlySpendRow(String month, BigDecimal amount) {
    }

    public record StatusCount(String label, long count) {
    }

    public record ExecutiveOverview(
            BigDecimal totalBudget,
            BigDecimal totalExpenditure,
            BigDecimal budgetUtilizationPercent,
            BigDecimal totalContractValue,
            BigDecimal totalPaid,
            long openAlerts,
            long criticalAlerts,
            long openAuditCases,
            BigDecimal amountAtRisk,
            int departmentCount,
            int projectCount,
            int vendorCount,
            int fiscalYear,
            List<DepartmentSpendRow> departmentSpending,
            List<CategorySpendRow> categorySpending,
            List<MonthlySpendRow> monthlyTrend,
            List<StatusCount> alertsByStatus,
            List<StatusCount> alertsBySeverity) {
    }

    public record DepartmentDetail(
            Long departmentId,
            String departmentName,
            BigDecimal budget,
            BigDecimal spent,
            BigDecimal utilizationPercent,
            List<CategorySpendRow> categories,
            List<MonthlySpendRow> monthlyTrend) {
    }

    public record ForecastPoint(String month, BigDecimal actual, BigDecimal forecast) {
    }

    public record BudgetForecast(String modelVersion, List<ForecastPoint> points,
                                 BigDecimal projectedYearEnd, String explanation) {
    }
}
