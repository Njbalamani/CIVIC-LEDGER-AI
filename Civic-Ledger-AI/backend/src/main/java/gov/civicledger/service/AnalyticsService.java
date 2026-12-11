package gov.civicledger.service;

import com.fasterxml.jackson.databind.JsonNode;
import gov.civicledger.domain.*;
import gov.civicledger.dto.AnalyticsDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class AnalyticsService {

    private final BudgetRepository budgets;
    private final ExpenditureRepository expenditures;
    private final PaymentRepository payments;
    private final ContractRepository contracts;
    private final AuditCaseRepository auditCases;
    private final AuditFindingRepository findings;
    private final AnomalyAlertRepository alerts;
    private final PublicProjectRepository projects;
    private final VendorRepository vendors;
    private final GovernmentDepartmentRepository departments;
    private final FiscalYearRepository fiscalYears;
    private final ProjectService projectService;
    private final ProcurementRepository procurements;
    private final TenderRepository tenders;
    private final BidRepository bids;
    private final AiClient ai;

    private static final List<DomainEnums.BudgetStatus> APPROVED = List.of(
            DomainEnums.BudgetStatus.APPROVED, DomainEnums.BudgetStatus.REVISED, DomainEnums.BudgetStatus.CLOSED);

    public AnalyticsService(BudgetRepository budgets, ExpenditureRepository expenditures,
                            PaymentRepository payments, ContractRepository contracts,
                            AuditCaseRepository auditCases, AuditFindingRepository findings,
                            AnomalyAlertRepository alerts, PublicProjectRepository projects,
                            VendorRepository vendors, GovernmentDepartmentRepository departments,
                            FiscalYearRepository fiscalYears, ProjectService projectService,
                            ProcurementRepository procurements, TenderRepository tenders,
                            BidRepository bids, AiClient ai) {
        this.budgets = budgets;
        this.expenditures = expenditures;
        this.payments = payments;
        this.contracts = contracts;
        this.auditCases = auditCases;
        this.findings = findings;
        this.alerts = alerts;
        this.projects = projects;
        this.vendors = vendors;
        this.departments = departments;
        this.fiscalYears = fiscalYears;
        this.projectService = projectService;
        this.procurements = procurements;
        this.tenders = tenders;
        this.bids = bids;
        this.ai = ai;
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.ExecutiveOverview executiveOverview(Integer year) {
        int fy = resolveYear(year);

        BigDecimal totalBudget = Money.amount(budgets.sumTotalForYear(fy, APPROVED));
        BigDecimal totalExpenditure = Money.amount(expenditures.sumForYear(fy));

        long openAlerts = alerts.countByStatus(DomainEnums.AlertStatus.OPEN);
        long criticalAlerts = alerts.countBySeverity(DomainEnums.AlertSeverity.CRITICAL);
        long openAuditCases = auditCases.countByStatus(DomainEnums.AuditCaseStatus.OPEN)
                + auditCases.countByStatus(DomainEnums.AuditCaseStatus.IN_PROGRESS);

        return new AnalyticsDtos.ExecutiveOverview(
                totalBudget, totalExpenditure, Money.percent(totalExpenditure, totalBudget),
                Money.amount(contracts.sumActiveContractValue()), Money.amount(payments.sumPaid()),
                openAlerts, criticalAlerts, openAuditCases, Money.amount(findings.sumOpenAmountAtRisk()),
                (int) departments.count(), (int) projects.count(), (int) vendors.count(), fy,
                departmentSpending(fy), categorySpending(fy), monthlyTrend(fy),
                alertCountsByStatus(), alertCountsBySeverity());
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.DepartmentDetail departmentDetail(Long departmentId, Integer year) {
        int fy = resolveYear(year);
        GovernmentDepartment dept = departments.findById(departmentId)
                .orElseThrow(() -> new NotFoundException("Department not found"));
        BigDecimal budget = Money.amount(budgets.sumTotalForDepartmentYear(fy, departmentId, APPROVED));
        BigDecimal spent = Money.amount(expenditures.sumForDepartmentYear(fy, departmentId));

        List<Expenditure> list = expenditures.findByDepartmentIdOrderByExpenditureDateDesc(departmentId).stream()
                .filter(e -> e.getFiscalYear().getYear() == fy).toList();

        Map<String, BigDecimal> byCategory = new TreeMap<>();
        Map<String, BigDecimal> byMonth = new TreeMap<>();
        for (Expenditure e : list) {
            byCategory.merge(e.getCategory().name(), e.getAmount(), BigDecimal::add);
            String month = e.getExpenditureDate().toString().substring(0, 7);
            byMonth.merge(month, e.getAmount(), BigDecimal::add);
        }
        List<AnalyticsDtos.CategorySpendRow> categories = byCategory.entrySet().stream()
                .map(en -> new AnalyticsDtos.CategorySpendRow(en.getKey(), Money.amount(en.getValue())))
                .toList();
        List<AnalyticsDtos.MonthlySpendRow> months = byMonth.entrySet().stream()
                .map(en -> new AnalyticsDtos.MonthlySpendRow(en.getKey(), Money.amount(en.getValue())))
                .toList();
        return new AnalyticsDtos.DepartmentDetail(dept.getId(), dept.getName(), budget, spent,
                Money.percent(spent, budget), categories, months);
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.BudgetForecast forecast(Integer year) {
        int fy = resolveYear(year);
        BigDecimal totalBudget = Money.amount(budgets.sumTotalForYear(fy, APPROVED));
        List<Map<String, Object>> series = new ArrayList<>();
        for (Object[] row : expenditures.sumByMonth(fy)) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("month", row[0]);
            point.put("amount", row[1]);
            series.add(point);
        }
        if (series.isEmpty()) {
            throw new IllegalStateException("No monthly expenditure data available for forecasting");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fiscal_year", fy);
        payload.put("budget_total", totalBudget);
        payload.put("monthly", series);

        JsonNode result = ai.forecast(payload);
        List<AnalyticsDtos.ForecastPoint> points = new ArrayList<>();
        for (JsonNode p : result.path("points")) {
            points.add(new AnalyticsDtos.ForecastPoint(
                    p.path("month").asText(),
                    p.hasNonNull("actual") ? BigDecimal.valueOf(p.get("actual").asDouble()) : null,
                    p.hasNonNull("forecast") ? BigDecimal.valueOf(p.get("forecast").asDouble()) : null));
        }
        return new AnalyticsDtos.BudgetForecast(result.path("model_version").asText("unknown"), points,
                BigDecimal.valueOf(result.path("projected_year_end").asDouble(0)),
                result.path("explanation").asText("Forecast generated from historical monthly spending."));
    }

    @Transactional(readOnly = true)
    public JsonNode procurementAnalysis() {
        List<Map<String, Object>> records = new ArrayList<>();
        for (Procurement p : procurements.findAllByOrderByCreatedAtDesc()) {
            List<Tender> tenderList = tenders.findByProcurementId(p.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("title", p.getTitle());
            m.put("type", p.getType().name());
            m.put("status", p.getStatus().name());
            m.put("department_id", p.getDepartment().getId());
            m.put("estimated_amount", p.getEstimatedAmount());
            m.put("awarded_amount", p.getAwardedAmount());
            m.put("vendor_id", p.getVendor() == null ? null : p.getVendor().getId());
            m.put("tender_count", tenderList.size());
            m.put("bid_count", tenderList.stream().mapToLong(t -> bids.countByTenderId(t.getId())).sum());
            m.put("start_date", p.getStartDate() == null ? null : p.getStartDate().toString());
            m.put("end_date", p.getEndDate() == null ? null : p.getEndDate().toString());
            records.add(m);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("records", records);
        return ai.procurementAnalysis(payload);
    }

    @Transactional(readOnly = true)
    public JsonNode projectRisk(Long projectId) {
        var detail = projectService.detail(projectId);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("project_id", detail.project().id());
        payload.put("approved_budget", detail.project().approvedBudget());
        payload.put("current_expenditure", detail.project().currentExpenditure());
        payload.put("progress_percent", detail.project().progressPercent());
        payload.put("status", detail.project().status());
        payload.put("planned_start", detail.project().plannedStart());
        payload.put("planned_end", detail.project().plannedEnd());
        payload.put("milestones", detail.milestones().stream().map(m -> Map.of(
                "planned_date", m.plannedDate() == null ? "" : m.plannedDate().toString(),
                "status", m.status(),
                "budget_amount", m.budgetAmount() == null ? BigDecimal.ZERO : m.budgetAmount())).toList());
        return ai.projectRisk(payload);
    }

    @Transactional(readOnly = true)
    public JsonNode summarize(Integer year) {
        var overview = executiveOverview(year);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fiscal_year", overview.fiscalYear());
        payload.put("total_budget", overview.totalBudget());
        payload.put("total_expenditure", overview.totalExpenditure());
        payload.put("utilization_percent", overview.budgetUtilizationPercent());
        payload.put("open_alerts", overview.openAlerts());
        payload.put("critical_alerts", overview.criticalAlerts());
        payload.put("department_spending", overview.departmentSpending());
        payload.put("category_spending", overview.categorySpending());
        return ai.summarize(payload);
    }

    private int resolveYear(Integer year) {
        if (year != null) {
            fiscalYears.findByYear(year).orElseThrow(() -> new NotFoundException("Fiscal year not found"));
            return year;
        }
        return fiscalYears.findAllByOrderByYearDesc().stream().findFirst()
                .map(FiscalYear::getYear)
                .orElse(LocalDate.now().getYear());
    }

    private List<AnalyticsDtos.DepartmentSpendRow> departmentSpending(int year) {
        Map<Long, BigDecimal> budgetMap = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (Object[] row : budgets.sumByDepartmentForYear(year, APPROVED)) {
            Long id = ((Number) row[0]).longValue();
            names.put(id, (String) row[1]);
            budgetMap.put(id, dec(row[2]));
        }
        Map<Long, BigDecimal> spentMap = new LinkedHashMap<>();
        for (Object[] row : expenditures.sumByDepartment(year)) {
            Long id = ((Number) row[0]).longValue();
            names.putIfAbsent(id, (String) row[1]);
            spentMap.put(id, dec(row[2]));
        }
        Set<Long> ids = new LinkedHashSet<>(names.keySet());
        List<AnalyticsDtos.DepartmentSpendRow> rows = new ArrayList<>();
        for (Long id : ids) {
            BigDecimal b = Money.amount(budgetMap.getOrDefault(id, BigDecimal.ZERO));
            BigDecimal s = Money.amount(spentMap.getOrDefault(id, BigDecimal.ZERO));
            rows.add(new AnalyticsDtos.DepartmentSpendRow(id, names.get(id), b, s, Money.percent(s, b)));
        }
        rows.sort(Comparator.comparing(AnalyticsDtos.DepartmentSpendRow::budget).reversed());
        return rows;
    }

    private List<AnalyticsDtos.CategorySpendRow> categorySpending(int year) {
        return expenditures.sumByCategory(year).stream()
                .map(row -> new AnalyticsDtos.CategorySpendRow((String) row[0], Money.amount(dec(row[1]))))
                .toList();
    }

    private List<AnalyticsDtos.MonthlySpendRow> monthlyTrend(int year) {
        return expenditures.sumByMonth(year).stream()
                .map(row -> new AnalyticsDtos.MonthlySpendRow((String) row[0], Money.amount(dec(row[1]))))
                .toList();
    }

    private List<AnalyticsDtos.StatusCount> alertCountsByStatus() {
        List<AnalyticsDtos.StatusCount> result = new ArrayList<>();
        for (DomainEnums.AlertStatus s : DomainEnums.AlertStatus.values()) {
            result.add(new AnalyticsDtos.StatusCount(s.name(), alerts.countByStatus(s)));
        }
        return result;
    }

    private List<AnalyticsDtos.StatusCount> alertCountsBySeverity() {
        List<AnalyticsDtos.StatusCount> result = new ArrayList<>();
        for (DomainEnums.AlertSeverity s : DomainEnums.AlertSeverity.values()) {
            result.add(new AnalyticsDtos.StatusCount(s.name(), alerts.countBySeverity(s)));
        }
        return result;
    }

    private BigDecimal dec(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return new BigDecimal(n.toString());
        return new BigDecimal(value.toString());
    }
}
