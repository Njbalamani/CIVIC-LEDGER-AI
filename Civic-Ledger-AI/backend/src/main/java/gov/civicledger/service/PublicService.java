package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.AnalyticsDtos;
import gov.civicledger.dto.ProjectDtos;
import gov.civicledger.dto.PublicDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class PublicService {

    private static final String DATA_NOTE =
            "This environment is seeded with clearly-labelled demonstration data. "
            + "Figures are synthetic and must not be presented as official government data. "
            + "Only records explicitly marked public are exposed; internal documents and itemised "
            + "transaction detail are withheld.";

    private final BudgetRepository budgets;
    private final ExpenditureRepository expenditures;
    private final GovernmentDepartmentRepository departments;
    private final PublicProjectRepository projects;
    private final PublicReportRepository reports;
    private final TenderRepository tenders;
    private final FiscalYearRepository fiscalYears;
    private final ProjectService projectService;

    public PublicService(BudgetRepository budgets, ExpenditureRepository expenditures,
                         GovernmentDepartmentRepository departments, PublicProjectRepository projects,
                         PublicReportRepository reports, TenderRepository tenders,
                         FiscalYearRepository fiscalYears, ProjectService projectService) {
        this.budgets = budgets;
        this.expenditures = expenditures;
        this.departments = departments;
        this.projects = projects;
        this.reports = reports;
        this.tenders = tenders;
        this.fiscalYears = fiscalYears;
        this.projectService = projectService;
    }

    @Transactional(readOnly = true)
    public PublicDtos.PublicOverview overview(Integer year) {
        int fy = resolveYear(year);
        List<DomainEnums.BudgetStatus> approved = List.of(DomainEnums.BudgetStatus.APPROVED,
                DomainEnums.BudgetStatus.REVISED, DomainEnums.BudgetStatus.CLOSED);
        BigDecimal budget = Money.amount(budgets.sumTotalForYear(fy, approved));
        BigDecimal spent = Money.amount(expenditures.sumForYear(fy));

        List<ProjectDtos.ProjectView> publicProjects = projects.findByPublicVisibleTrueOrderByPlannedEndAsc()
                .stream().map(projectService::view).toList();

        int activeTenders = tenders.findByStatusOrderByPublishDateDesc(DomainEnums.TenderStatus.PUBLISHED).size();

        return new PublicDtos.PublicOverview(fy, budget, spent, Money.percent(spent, budget),
                (int) departments.count(), publicProjects.size(), activeTenders,
                departmentSpending(fy), categorySpending(fy), monthlyTrend(fy),
                publicProjects, publicReports(), DATA_NOTE);
    }

    @Transactional(readOnly = true)
    public List<ProjectDtos.ProjectView> projects() {
        return projects.findByPublicVisibleTrueOrderByPlannedEndAsc().stream()
                .map(projectService::view).toList();
    }

    @Transactional(readOnly = true)
    public ProjectDtos.ProjectDetail project(Long id) {
        return projectService.publicDetail(id);
    }

    @Transactional(readOnly = true)
    public List<PublicDtos.PublicReportView> publicReports() {
        return reports.findByPublicVisibleTrueOrderByPublishedAtDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<PublicDtos.PublicTender> procurement(String query) {
        Set<DomainEnums.TenderStatus> publicStatuses = EnumSet.of(DomainEnums.TenderStatus.PUBLISHED,
                DomainEnums.TenderStatus.CLOSED, DomainEnums.TenderStatus.EVALUATED,
                DomainEnums.TenderStatus.AWARDED);
        String q = query == null ? "" : query.trim().toLowerCase();
        return tenders.findAllByOrderByPublishDateDesc().stream()
                .filter(t -> publicStatuses.contains(t.getStatus()))
                .filter(t -> q.isEmpty()
                        || t.getTitle().toLowerCase().contains(q)
                        || t.getTenderNumber().toLowerCase().contains(q)
                        || t.getDepartment().getName().toLowerCase().contains(q))
                .map(t -> new PublicDtos.PublicTender(t.getTenderNumber(), t.getTitle(),
                        t.getDepartment().getName(), Money.amount(t.getEstimatedValue()),
                        t.getPublishDate(), t.getClosingDate(), t.getStatus().name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.DepartmentSpendRow> departmentSpendingPublic(Integer year) {
        return departmentSpending(resolveYear(year));
    }

    private int resolveYear(Integer year) {
        if (year != null) {
            fiscalYears.findByYear(year).orElseThrow(() -> new NotFoundException("Fiscal year not found"));
            return year;
        }
        return fiscalYears.findAllByOrderByYearDesc().stream().findFirst()
                .map(FiscalYear::getYear).orElse(LocalDate.now().getYear());
    }

    private List<AnalyticsDtos.DepartmentSpendRow> departmentSpending(int year) {
        List<DomainEnums.BudgetStatus> approved = List.of(DomainEnums.BudgetStatus.APPROVED,
                DomainEnums.BudgetStatus.REVISED, DomainEnums.BudgetStatus.CLOSED);
        Map<Long, BigDecimal> budgetMap = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (Object[] row : budgets.sumByDepartmentForYear(year, approved)) {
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
        List<AnalyticsDtos.DepartmentSpendRow> rows = new ArrayList<>();
        for (Long id : names.keySet()) {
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

    private PublicDtos.PublicReportView view(PublicReport r) {
        return new PublicDtos.PublicReportView(r.getId(), r.getTitle(), r.getReportType().name(),
                r.getPeriod(), r.getSummary(), r.getPublishedAt(), r.getPublishedBy(), r.getDocumentRef());
    }

    private BigDecimal dec(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number n) return new BigDecimal(n.toString());
        return new BigDecimal(value.toString());
    }
}
