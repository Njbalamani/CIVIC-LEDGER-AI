package gov.civicledger.config;

import gov.civicledger.domain.*;
import gov.civicledger.repo.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * Seeds a deterministic, clearly-labelled DEMONSTRATION dataset. Figures are
 * synthetic and are never presented as official government data.
 */
@Component
@ConditionalOnProperty(name = "civicledger.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final GovernmentDepartmentRepository departments;
    private final FiscalYearRepository fiscalYears;
    private final BudgetRepository budgets;
    private final BudgetAllocationRepository allocations;
    private final BudgetRevisionRepository revisions;
    private final VendorRepository vendors;
    private final ExpenditureRepository expenditures;
    private final ProcurementRepository procurements;
    private final TenderRepository tenders;
    private final BidRepository bids;
    private final ContractRepository contracts;
    private final PaymentRepository payments;
    private final PublicProjectRepository projects;
    private final ProjectMilestoneRepository milestones;
    private final AuditCaseRepository auditCases;
    private final AuditFindingRepository findings;
    private final PublicReportRepository reports;
    private final AuditLogRepository auditLogs;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    private final Random random = new Random(42);
    private final Map<String, GovernmentDepartment> deptByCode = new LinkedHashMap<>();
    private final Map<Long, List<BudgetAllocation>> allocByBudget = new HashMap<>();
    private final Map<String, Vendor> vendorByKey = new LinkedHashMap<>();

    public DataSeeder(GovernmentDepartmentRepository departments, FiscalYearRepository fiscalYears,
                      BudgetRepository budgets, BudgetAllocationRepository allocations,
                      BudgetRevisionRepository revisions, VendorRepository vendors,
                      ExpenditureRepository expenditures, ProcurementRepository procurements,
                      TenderRepository tenders, BidRepository bids, ContractRepository contracts,
                      PaymentRepository payments, PublicProjectRepository projects,
                      ProjectMilestoneRepository milestones, AuditCaseRepository auditCases,
                      AuditFindingRepository findings, PublicReportRepository reports,
                      AuditLogRepository auditLogs, AppUserRepository users, PasswordEncoder encoder) {
        this.departments = departments;
        this.fiscalYears = fiscalYears;
        this.budgets = budgets;
        this.allocations = allocations;
        this.revisions = revisions;
        this.vendors = vendors;
        this.expenditures = expenditures;
        this.procurements = procurements;
        this.tenders = tenders;
        this.bids = bids;
        this.contracts = contracts;
        this.payments = payments;
        this.projects = projects;
        this.milestones = milestones;
        this.auditCases = auditCases;
        this.findings = findings;
        this.reports = reports;
        this.auditLogs = auditLogs;
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (departments.count() > 0) {
            return;
        }
        seedDepartments();
        FiscalYear fy2025 = fiscalYear(2025, "Fiscal Year 2025",
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), DomainEnums.FiscalYearStatus.CLOSED);
        FiscalYear fy2026 = fiscalYear(2026, "Fiscal Year 2026",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), DomainEnums.FiscalYearStatus.OPEN);
        seedUsers();
        seedVendors();
        Map<String, Budget> b2025 = seedBudgets(fy2025, 0.9);
        Map<String, Budget> b2026 = seedBudgets(fy2026, 1.0);
        seedProjectsAndExpenditures();
        seedRevisions(b2026);
        seedProcurement();
        seedAudit();
        seedReports(b2026);
        seedAuditLogs();
    }

    private void seedDepartments() {
        dept("DOH", "Department of Health", "Public health services, hospitals and disease prevention");
        dept("DOE", "Department of Education", "Schools, curriculum and education support services");
        dept("DOT", "Department of Transport", "Roads, public transit and infrastructure delivery");
        dept("DOF", "Department of Finance", "Budget management, revenue and treasury operations");
        dept("DICT", "Department of Digital Services", "Government technology and digital platforms");
        dept("DOA", "Department of Agriculture", "Food security, irrigation and rural development");
    }

    private void dept(String code, String name, String description) {
        GovernmentDepartment d = new GovernmentDepartment();
        d.setCode(code);
        d.setName(name);
        d.setDescription(description);
        d.setContactEmail(code.toLowerCase() + "@civicledger.example");
        departments.save(d);
        deptByCode.put(code, d);
    }

    private FiscalYear fiscalYear(int year, String name, LocalDate start, LocalDate end,
                                 DomainEnums.FiscalYearStatus status) {
        FiscalYear fy = new FiscalYear();
        fy.setYear(year);
        fy.setName(name);
        fy.setStartDate(start);
        fy.setEndDate(end);
        fy.setStatus(status);
        return fiscalYears.save(fy);
    }

    private void seedUsers() {
        user("admin", "Amara Okafor", "admin@civicledger.example", DomainEnums.Role.FINANCE_ADMIN, null);
        user("dept.officer", "Liang Wei", "officer@civicledger.example", DomainEnums.Role.DEPARTMENT_OFFICER, "DOH");
        user("procurement", "Sofia Ramirez", "procurement@civicledger.example", DomainEnums.Role.PROCUREMENT_OFFICER, null);
        user("auditor", "Daniel Mensah", "auditor@civicledger.example", DomainEnums.Role.AUDITOR, null);
        user("public", "Public Visitor", "public@civicledger.example", DomainEnums.Role.PUBLIC, null);
    }

    private void user(String username, String name, String email, DomainEnums.Role role, String deptCode) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode("Password123!"));
        u.setFullName(name);
        u.setEmail(email);
        u.setRole(role);
        if (deptCode != null) {
            u.setDepartment(deptByCode.get(deptCode));
        }
        users.save(u);
    }

    private void seedVendors() {
        vendor("meridian", "Meridian Construction Ltd", "REG-1001", DomainEnums.VendorCategory.WORKS, "LOW");
        vendor("northbridge", "NorthBridge Supplies", "REG-1002", DomainEnums.VendorCategory.GOODS, "LOW");
        vendor("apex", "Apex Health Systems", "REG-1003", DomainEnums.VendorCategory.HEALTH, "MEDIUM");
        vendor("quantum", "Quantum IT Partners", "REG-1004", DomainEnums.VendorCategory.IT, "MEDIUM");
        vendor("greenline", "GreenLine Consulting", "REG-1005", DomainEnums.VendorCategory.CONSULTING, "HIGH");
        vendor("horizon", "Horizon Logistics", "REG-1006", DomainEnums.VendorCategory.SERVICES, "LOW");
        vendor("silveroak", "SilverOak Education Resources", "REG-1007", DomainEnums.VendorCategory.EDUCATION, "LOW");
        vendor("atlas", "Atlas Infrastructure Group", "REG-1008", DomainEnums.VendorCategory.WORKS, "MEDIUM");
    }

    private void vendor(String key, String name, String reg, DomainEnums.VendorCategory category, String risk) {
        Vendor v = new Vendor();
        v.setName(name);
        v.setRegistrationNumber(reg);
        v.setTaxId("TAX-" + reg);
        v.setCategory(category);
        v.setContactEmail(key + "@vendor.example");
        v.setPhone("+1-555-01" + (10 + vendorByKey.size()));
        v.setAddress("Industrial Zone, Block " + (vendorByKey.size() + 1));
        v.setQualified(true);
        v.setQualificationNotes("Qualification verified. Synthetic demonstration record.");
        v.setRiskRating(risk);
        vendors.save(v);
        vendorByKey.put(key, v);
    }

    private Map<String, Budget> seedBudgets(FiscalYear fy, double factor) {
        Map<String, Budget> result = new LinkedHashMap<>();
        result.put("DOH", budget(fy, "DOH", "Health Service Delivery Budget", 30_000_000, factor,
                DomainEnums.SpendingCategory.HEALTHCARE, DomainEnums.SpendingCategory.OPERATIONS));
        result.put("DOE", budget(fy, "DOE", "Education Service Budget", 22_000_000, factor,
                DomainEnums.SpendingCategory.EDUCATION, DomainEnums.SpendingCategory.OPERATIONS));
        result.put("DOT", budget(fy, "DOT", "Transport Infrastructure Budget", 9_000_000, factor,
                DomainEnums.SpendingCategory.INFRASTRUCTURE, DomainEnums.SpendingCategory.CAPITAL));
        result.put("DOF", budget(fy, "DOF", "Finance and Treasury Budget", 12_000_000, factor,
                DomainEnums.SpendingCategory.OPERATIONS, DomainEnums.SpendingCategory.DEBT_SERVICE));
        result.put("DICT", budget(fy, "DICT", "Digital Government Budget", 15_000_000, factor,
                DomainEnums.SpendingCategory.ICT, DomainEnums.SpendingCategory.CAPITAL));
        result.put("DOA", budget(fy, "DOA", "Agriculture Development Budget", 10_000_000, factor,
                DomainEnums.SpendingCategory.OTHER, DomainEnums.SpendingCategory.OPERATIONS));
        return result;
    }

    private Budget budget(FiscalYear fy, String deptCode, String title, double base,
                          double factor, DomainEnums.SpendingCategory primary,
                          DomainEnums.SpendingCategory secondary) {
        GovernmentDepartment d = deptByCode.get(deptCode);
        BigDecimal total = BigDecimal.valueOf(base).multiply(BigDecimal.valueOf(factor))
                .setScale(4, java.math.RoundingMode.HALF_UP);
        Budget b = new Budget();
        b.setFiscalYear(fy);
        b.setDepartment(d);
        b.setTitle(title + " " + fy.getYear());
        b.setStatus(fy.getStatus() == DomainEnums.FiscalYearStatus.CLOSED
                ? DomainEnums.BudgetStatus.CLOSED : DomainEnums.BudgetStatus.APPROVED);
        b.setTotalAmount(total);
        b.setCreatedBy("seed");
        b.setApprovedBy("seed");
        b.setApprovedAt(Instant.now().minusSeconds(60L * 60 * 24 * 60));
        budgets.save(b);

        BigDecimal primaryAmount = total.multiply(BigDecimal.valueOf(0.6)).setScale(4, java.math.RoundingMode.HALF_UP);
        BigDecimal secondaryAmount = total.subtract(primaryAmount);
        List<BudgetAllocation> list = new ArrayList<>();
        list.add(allocation(b, "Core Service Delivery", primary, primaryAmount));
        list.add(allocation(b, "Capital and Support Programmes", secondary, secondaryAmount));
        allocByBudget.put(b.getId(), list);
        return b;
    }

    private BudgetAllocation allocation(Budget b, String program, DomainEnums.SpendingCategory category,
                                        BigDecimal amount) {
        BudgetAllocation a = new BudgetAllocation();
        a.setBudget(b);
        a.setProgramName(program);
        a.setCategory(category);
        a.setAllocatedAmount(amount);
        a.setDescription("Synthetic demonstration allocation");
        return allocations.save(a);
    }

    private void seedProjectsAndExpenditures() {
        FiscalYear fy2025 = fiscalYears.findByYear(2025).orElseThrow();
        FiscalYear fy2026 = fiscalYears.findByYear(2026).orElseThrow();
        Map<Long, Budget> budget2026ByDept = new HashMap<>();
        Map<Long, Budget> budget2025ByDept = new HashMap<>();
        budgets.findAll().forEach(b -> {
            if (b.getFiscalYear().getYear() == 2026) budget2026ByDept.put(b.getDepartment().getId(), b);
            if (b.getFiscalYear().getYear() == 2025) budget2025ByDept.put(b.getDepartment().getId(), b);
        });

        // Projects
        PublicProject highways = project("PJ-HWY-001", "Northern Highway Rehabilitation", "DOT",
                "Rehabilitation of 42km of the northern highway corridor", 4_200_000, 62,
                DomainEnums.ProjectStatus.IN_PROGRESS, LocalDate.of(2026, 1, 15), LocalDate.of(2026, 12, 20), true);
        PublicProject hospital = project("PJ-HOSP-002", "Regional Hospital Wing", "DOH",
                "Construction of a 120-bed regional hospital wing", 2_800_000, 48,
                DomainEnums.ProjectStatus.IN_PROGRESS, LocalDate.of(2026, 2, 1), LocalDate.of(2027, 3, 31), true);
        PublicProject schools = project("PJ-SCH-003", "Rural School Reconstruction", "DOE",
                "Reconstruction of 15 rural schools damaged by flooding", 1_500_000, 90,
                DomainEnums.ProjectStatus.IN_PROGRESS, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 10, 30), true);
        PublicProject water = project("PJ-WATER-004", "Clean Water Network", "DOT",
                "Extension of the municipal clean water pipeline network", 2_100_000, 35,
                DomainEnums.ProjectStatus.DELAYED, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 30), true);
        PublicProject digital = project("PJ-DIG-005", "Digital Services Platform", "DICT",
                "Unified citizen digital services platform", 1_200_000, 74,
                DomainEnums.ProjectStatus.IN_PROGRESS, LocalDate.of(2026, 1, 20), LocalDate.of(2027, 1, 15), true);
        PublicProject irrigation = project("PJ-AGRI-006", "Irrigation Modernisation", "DOA",
                "Modernisation of irrigation canals in three districts", 1_800_000, 20,
                DomainEnums.ProjectStatus.PLANNED, LocalDate.of(2026, 5, 1), LocalDate.of(2027, 6, 30), true);

        milestone(highways, "Design and survey", LocalDate.of(2026, 2, 28), DomainEnums.MilestoneStatus.COMPLETED, 300_000);
        milestone(highways, "Phase 1 earthworks", LocalDate.of(2026, 6, 30), DomainEnums.MilestoneStatus.COMPLETED, 1_200_000);
        milestone(highways, "Phase 2 paving", LocalDate.of(2026, 11, 30), DomainEnums.MilestoneStatus.IN_PROGRESS, 2_100_000);
        milestone(hospital, "Foundation works", LocalDate.of(2026, 5, 31), DomainEnums.MilestoneStatus.COMPLETED, 700_000);
        milestone(hospital, "Structural frame", LocalDate.of(2026, 12, 31), DomainEnums.MilestoneStatus.IN_PROGRESS, 1_400_000);
        milestone(schools, "Roofing complete", LocalDate.of(2026, 7, 15), DomainEnums.MilestoneStatus.COMPLETED, 600_000);
        milestone(schools, "Handover", LocalDate.of(2026, 10, 30), DomainEnums.MilestoneStatus.PENDING, 400_000);
        milestone(water, "Pipeline procurement", LocalDate.of(2026, 6, 30), DomainEnums.MilestoneStatus.DELAYED, 900_000);
        milestone(water, "Network connection", LocalDate.of(2026, 12, 31), DomainEnums.MilestoneStatus.PENDING, 1_000_000);
        milestone(digital, "Platform beta", LocalDate.of(2026, 9, 30), DomainEnums.MilestoneStatus.COMPLETED, 500_000);
        milestone(digital, "National rollout", LocalDate.of(2026, 12, 31), DomainEnums.MilestoneStatus.IN_PROGRESS, 600_000);
        milestone(irrigation, "Environmental assessment", LocalDate.of(2026, 8, 31), DomainEnums.MilestoneStatus.PENDING, 250_000);

        // Monthly department expenditures for 2025 (12 months) and 2026 (11 months, Jan-Nov)
        for (int year : List.of(2025, 2026)) {
            FiscalYear fy = year == 2025 ? fy2025 : fy2026;
            Map<Long, Budget> budgetMap = year == 2025 ? budget2025ByDept : budget2026ByDept;
            int months = year == 2025 ? 12 : 11;
            int seq = 1;
            for (GovernmentDepartment d : deptByCode.values()) {
                Budget b = budgetMap.get(d.getId());
                List<BudgetAllocation> allocs = allocByBudget.get(b.getId());
                BigDecimal monthlyBase = b.getTotalAmount()
                        .divide(BigDecimal.valueOf(12), 4, java.math.RoundingMode.HALF_UP);
                for (int m = 1; m <= months; m++) {
                    BigDecimal factor = BigDecimal.valueOf(0.55 + random.nextDouble() * 0.4);
                    BigDecimal amount = monthlyBase.multiply(factor)
                            .setScale(2, java.math.RoundingMode.HALF_UP);
                    BudgetAllocation alloc = allocs.get(random.nextInt(allocs.size()));
                    Vendor v = randomVendor();
                    LocalDate date = LocalDate.of(year, m, 5 + random.nextInt(20));
                    expenditure(d, fy, alloc, v, alloc.getCategory(), amount, date,
                            "Monthly operational expenditure", "INV-" + d.getCode() + "-" + year + "-" + String.format("%03d", seq++),
                            null);
                }
            }
        }

        // Project-linked expenditure (2026)
        projectSpend(highways, budget2026ByDept, fy2026, 1_900_000, 4);
        projectSpend(hospital, budget2026ByDept, fy2026, 1_350_000, 3);
        projectSpend(schools, budget2026ByDept, fy2026, 1_120_000, 3);
        projectSpend(water, budget2026ByDept, fy2026, 820_000, 2);
        projectSpend(digital, budget2026ByDept, fy2026, 760_000, 3);
        projectSpend(irrigation, budget2026ByDept, fy2026, 310_000, 1);

        // Signal-generating records (clearly part of synthetic demo data)
        Budget dohBudget = budget2026ByDept.get(deptByCode.get("DOH").getId());
        BudgetAllocation dohAlloc = allocByBudget.get(dohBudget.getId()).get(1);
        expenditure(deptByCode.get("DOH"), fy2026, dohAlloc, vendorByKey.get("greenline"),
                DomainEnums.SpendingCategory.OTHER, new BigDecimal("6500000.00"),
                LocalDate.of(2026, 9, 18), "High-value consulting engagement (synthetic outlier)",
                "INV-SUSPECT-9001", null);

        Vendor apex = vendorByKey.get("apex");
        expenditure(deptByCode.get("DOH"), fy2026, dohAlloc, apex,
                DomainEnums.SpendingCategory.HEALTHCARE, new BigDecimal("412500.00"),
                LocalDate.of(2026, 4, 10), "Medical equipment batch 7 (duplicate reference A)",
                "DUP-EXP-777", null);
        expenditure(deptByCode.get("DOH"), fy2026, dohAlloc, apex,
                DomainEnums.SpendingCategory.HEALTHCARE, new BigDecimal("412500.00"),
                LocalDate.of(2026, 4, 13), "Medical equipment batch 7 (duplicate reference B)",
                "DUP-EXP-777", null);

        Budget dotBudget = budget2026ByDept.get(deptByCode.get("DOT").getId());
        BudgetAllocation dotAlloc = allocByBudget.get(dotBudget.getId()).get(0);
        expenditure(deptByCode.get("DOT"), fy2026, dotAlloc, vendorByKey.get("atlas"),
                DomainEnums.SpendingCategory.INFRASTRUCTURE, new BigDecimal("1800000.00"),
                LocalDate.of(2026, 8, 22), "Emergency road works variation order",
                "INV-DOT-EXTRA-1", null);
    }

    private void projectSpend(PublicProject p, Map<Long, Budget> budgetMap, FiscalYear fy,
                              double total, int parts) {
        Budget b = budgetMap.get(p.getDepartment().getId());
        List<BudgetAllocation> allocs = allocByBudget.get(b.getId());
        BigDecimal each = BigDecimal.valueOf(total / parts).setScale(2, java.math.RoundingMode.HALF_UP);
        for (int i = 0; i < parts; i++) {
            BudgetAllocation alloc = allocs.get(0);
            Vendor v = switch (p.getDepartment().getCode()) {
                case "DOT" -> vendorByKey.get(i % 2 == 0 ? "meridian" : "atlas");
                case "DOH" -> vendorByKey.get("apex");
                case "DOE" -> vendorByKey.get("silveroak");
                case "DICT" -> vendorByKey.get("quantum");
                default -> randomVendor();
            };
            expenditure(p.getDepartment(), fy, alloc, v, alloc.getCategory(), each,
                    LocalDate.of(2026, 2 + (i * 2), 12),
                    "Project expenditure for " + p.getCode(), "INV-" + p.getCode() + "-" + (i + 1), p);
        }
    }

    private PublicProject project(String code, String name, String deptCode, String description,
                                  double budget, int progress, DomainEnums.ProjectStatus status,
                                  LocalDate start, LocalDate end, boolean visible) {
        PublicProject p = new PublicProject();
        p.setCode(code);
        p.setName(name);
        p.setDepartment(deptByCode.get(deptCode));
        p.setDescription(description);
        p.setApprovedBudget(BigDecimal.valueOf(budget).setScale(4, java.math.RoundingMode.HALF_UP));
        p.setProgressPercent(BigDecimal.valueOf(progress));
        p.setStatus(status);
        p.setPlannedStart(start);
        p.setPlannedEnd(end);
        if (status == DomainEnums.ProjectStatus.IN_PROGRESS || status == DomainEnums.ProjectStatus.DELAYED) {
            p.setActualStart(start);
        }
        p.setLocation("Region " + (char) ('A' + random.nextInt(5)));
        p.setPublicVisible(visible);
        return projects.save(p);
    }

    private void milestone(PublicProject p, String title, LocalDate planned,
                           DomainEnums.MilestoneStatus status, double budget) {
        ProjectMilestone m = new ProjectMilestone();
        m.setProject(p);
        m.setTitle(title);
        m.setPlannedDate(planned);
        m.setStatus(status);
        m.setBudgetAmount(BigDecimal.valueOf(budget).setScale(4, java.math.RoundingMode.HALF_UP));
        if (status == DomainEnums.MilestoneStatus.COMPLETED) {
            m.setActualDate(planned.minusDays(random.nextInt(10)));
            m.setSpentAmount(m.getBudgetAmount());
        }
        milestones.save(m);
    }

    private void expenditure(GovernmentDepartment d, FiscalYear fy, BudgetAllocation alloc, Vendor v,
                             DomainEnums.SpendingCategory category, BigDecimal amount, LocalDate date,
                             String description, String invoice, PublicProject project) {
        Expenditure e = new Expenditure();
        e.setDepartment(d);
        e.setFiscalYear(fy);
        e.setBudgetAllocation(alloc);
        e.setVendor(v);
        e.setProject(project);
        e.setCategory(category);
        e.setAmount(amount.setScale(4, java.math.RoundingMode.HALF_UP));
        e.setExpenditureDate(date);
        e.setDescription(description);
        e.setInvoiceReference(invoice);
        e.setPaymentReference("PAY-" + invoice.replace("INV-", ""));
        e.setStatus(DomainEnums.ExpenditureStatus.PAID);
        e.setCreatedBy("seed");
        expenditures.save(e);
        if (project != null) {
            BigDecimal total = expenditures.sumForProject(project.getId());
            project.setCurrentExpenditure(total);
        }
    }

    private Vendor randomVendor() {
        List<Vendor> list = new ArrayList<>(vendorByKey.values());
        return list.get(random.nextInt(list.size()));
    }

    private void seedRevisions(Map<String, Budget> b2026) {
        Budget dof = b2026.get("DOF");
        BudgetRevision r = new BudgetRevision();
        r.setBudget(dof);
        r.setRevisionNumber(1);
        r.setPreviousAmount(dof.getTotalAmount());
        BigDecimal newAmount = dof.getTotalAmount().add(new BigDecimal("1000000.0000"));
        r.setNewAmount(newAmount);
        r.setReason("Additional allocation for treasury system modernisation");
        r.setStatus(DomainEnums.RevisionStatus.APPROVED);
        r.setRequestedBy("dept.officer");
        r.setApprovedBy("admin");
        r.setDecidedAt(Instant.now().minusSeconds(86400L * 20));
        revisions.save(r);
        dof.setTotalAmount(newAmount);
        dof.setVersion(2);
        dof.setStatus(DomainEnums.BudgetStatus.REVISED);
    }

    private void seedProcurement() {
        FiscalYear fy2026 = fiscalYears.findByYear(2026).orElseThrow();
        Map<String, Budget> b2026 = new HashMap<>();
        budgets.findAll().stream().filter(b -> b.getFiscalYear().getId().equals(fy2026.getId()))
                .forEach(b -> b2026.put(b.getDepartment().getCode(), b));

        // Completed historical procurement
        Procurement auditServices = procurement("Financial Audit Services 2026", "DOF",
                b2026.get("DOF"), DomainEnums.ProcurementType.RESTRICTED_TENDER,
                DomainEnums.ProcurementStatus.COMPLETED, 350_000);
        auditServices.setVendor(vendorByKey.get("greenline"));
        auditServices.setAwardedAmount(new BigDecimal("340000.0000"));
        Tender t4 = tender("TND-2026-004", "Financial Audit Services", "DOF", auditServices, 350_000,
                LocalDate.of(2026, 1, 10), LocalDate.of(2026, 2, 10),
                DomainEnums.TenderStatus.AWARDED);
        bid(t4, "greenline", 340_000, DomainEnums.BidStatus.AWARDED, 88);
        bid(t4, "silveroak", 355_000, DomainEnums.BidStatus.REJECTED, 79);
        contract("CT-2026-003", auditServices, t4, "greenline", 340_000, LocalDate.of(2026, 2, 20),
                LocalDate.of(2026, 2, 25), LocalDate.of(2026, 8, 31), DomainEnums.ContractStatus.COMPLETED);

        // Highway procurement
        Procurement highways = procurement("Regional Highway Rehabilitation", "DOT",
                b2026.get("DOT"), DomainEnums.ProcurementType.OPEN_TENDER,
                DomainEnums.ProcurementStatus.CONTRACTED, 4_200_000);
        Tender t1 = tender("TND-2026-001", "Northern Highway Rehabilitation Works", "DOT", highways,
                4_200_000, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 2, 5), DomainEnums.TenderStatus.AWARDED);
        bid(t1, "meridian", 4_050_000, DomainEnums.BidStatus.AWARDED, 91);
        bid(t1, "atlas", 4_300_000, DomainEnums.BidStatus.REJECTED, 85);
        bid(t1, "northbridge", 3_900_000, DomainEnums.BidStatus.DISQUALIFIED, 42);
        highways.setVendor(vendorByKey.get("meridian"));
        highways.setAwardedAmount(new BigDecimal("4050000.0000"));
        contract("CT-2026-001", highways, t1, "meridian", 4_050_000, LocalDate.of(2026, 2, 15),
                LocalDate.of(2026, 2, 20), LocalDate.of(2026, 12, 20), DomainEnums.ContractStatus.ACTIVE);

        // Hospital equipment procurement
        Procurement hospital = procurement("Hospital Equipment Modernisation", "DOH",
                b2026.get("DOH"), DomainEnums.ProcurementType.OPEN_TENDER,
                DomainEnums.ProcurementStatus.AWARDED, 2_800_000);
        Tender t2 = tender("TND-2026-002", "Hospital Equipment Modernisation", "DOH", hospital,
                2_800_000, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 1), DomainEnums.TenderStatus.AWARDED);
        bid(t2, "apex", 2_650_000, DomainEnums.BidStatus.AWARDED, 90);
        bid(t2, "quantum", 2_900_000, DomainEnums.BidStatus.REJECTED, 76);
        hospital.setVendor(vendorByKey.get("apex"));
        hospital.setAwardedAmount(new BigDecimal("2650000.0000"));
        contract("CT-2026-002", hospital, t2, "apex", 2_650_000, LocalDate.of(2026, 3, 12),
                LocalDate.of(2026, 3, 20), LocalDate.of(2027, 3, 19), DomainEnums.ContractStatus.ACTIVE);

        // Cloud migration tender in progress
        Procurement cloud = procurement("Government Cloud Migration", "DICT",
                b2026.get("DICT"), DomainEnums.ProcurementType.OPEN_TENDER,
                DomainEnums.ProcurementStatus.TENDERING, 1_200_000);
        Tender t3 = tender("TND-2026-003", "Government Cloud Migration Services", "DICT", cloud,
                1_200_000, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 9, 1), DomainEnums.TenderStatus.EVALUATED);
        bid(t3, "quantum", 1_150_000, DomainEnums.BidStatus.TECHNICALLY_QUALIFIED, 87);
        bid(t3, "horizon", 1_240_000, DomainEnums.BidStatus.UNDER_EVALUATION, 71);

        // Textbook supply planned
        procurement("School Textbook Supply 2027", "DOE", b2026.get("DOE"),
                DomainEnums.ProcurementType.REQUEST_FOR_QUOTATION,
                DomainEnums.ProcurementStatus.PLANNED, 900_000);

        // Payments, including a duplicate invoice pattern for review
        payment("apex", null, hospital, "INV-DUP-778", 530_000, LocalDate.of(2026, 3, 12), "PMT-2026-0301",
                "Hospital equipment milestone payment");
        payment("apex", null, hospital, "INV-DUP-778", 530_000, LocalDate.of(2026, 3, 15), "PMT-2026-0302",
                "Hospital equipment milestone payment (duplicate reference)");
        payment("meridian", null, highways, "INV-MER-2026-01", 1_200_000, LocalDate.of(2026, 4, 2),
                "PMT-2026-0401", "Highway works progress payment 1");
        payment("meridian", null, highways, "INV-MER-2026-02", 1_050_000, LocalDate.of(2026, 8, 14),
                "PMT-2026-0801", "Highway works progress payment 2");
        payment("greenline", null, null, "INV-GL-2026-99", 1_900_000, LocalDate.of(2026, 9, 20),
                "PMT-2026-0901", "Consulting services payment (synthetic outlier)");
        payment("quantum", null, cloud, "INV-QT-2026-10", 250_000, LocalDate.of(2026, 7, 7),
                "PMT-2026-0701", "Platform licensing payment");
        payment("horizon", null, null, "INV-HZ-2026-05", 180_000, LocalDate.of(2026, 6, 11),
                "PMT-2026-0601", "Logistics services payment");
        for (int i = 0; i < 14; i++) {
            Vendor v = randomVendor();
            payment(v, null, null, "INV-GEN-2026-" + (100 + i),
                    50_000 + random.nextInt(400_000), LocalDate.of(2026, 1 + (i % 10), 8 + (i % 15)),
                    "PMT-GEN-" + (100 + i), "Operational supplier payment");
        }
    }

    private Procurement procurement(String title, String deptCode, Budget budget,
                                    DomainEnums.ProcurementType type,
                                    DomainEnums.ProcurementStatus status, double estimated) {
        Procurement p = new Procurement();
        p.setTitle(title);
        p.setDepartment(deptByCode.get(deptCode));
        p.setBudget(budget);
        p.setType(type);
        p.setStatus(status);
        p.setEstimatedAmount(BigDecimal.valueOf(estimated).setScale(4, java.math.RoundingMode.HALF_UP));
        p.setStartDate(LocalDate.of(2026, 1, 1));
        p.setEndDate(LocalDate.of(2026, 12, 31));
        p.setDescription("Synthetic demonstration procurement record");
        return procurements.save(p);
    }

    private Tender tender(String number, String title, String deptCode, Procurement p, double value,
                          LocalDate publish, LocalDate close, DomainEnums.TenderStatus status) {
        Tender t = new Tender();
        t.setTenderNumber(number);
        t.setTitle(title);
        t.setDescription("Synthetic demonstration tender");
        t.setDepartment(deptByCode.get(deptCode));
        t.setProcurement(p);
        t.setEstimatedValue(BigDecimal.valueOf(value).setScale(4, java.math.RoundingMode.HALF_UP));
        t.setPublishDate(publish);
        t.setClosingDate(close);
        t.setStatus(status);
        return tenders.save(t);
    }

    private void bid(Tender t, String vendorKey, double amount, DomainEnums.BidStatus status, int score) {
        Bid b = new Bid();
        b.setTender(t);
        b.setVendor(vendorByKey.get(vendorKey));
        b.setAmount(BigDecimal.valueOf(amount).setScale(4, java.math.RoundingMode.HALF_UP));
        b.setStatus(status);
        b.setTechnicalScore(BigDecimal.valueOf(score));
        b.setFinancialScore(BigDecimal.valueOf(Math.min(99, score + 3)));
        b.setComments("Synthetic demonstration bid");
        bids.save(b);
    }

    private void contract(String number, Procurement p, Tender t, String vendorKey, double value,
                          LocalDate signed, LocalDate start, LocalDate end, DomainEnums.ContractStatus status) {
        Contract c = new Contract();
        c.setContractNumber(number);
        c.setProcurement(p);
        c.setTender(t);
        c.setVendor(vendorByKey.get(vendorKey));
        c.setValue(BigDecimal.valueOf(value).setScale(4, java.math.RoundingMode.HALF_UP));
        c.setSignedDate(signed);
        c.setStartDate(start);
        c.setEndDate(end);
        c.setStatus(status);
        contracts.save(c);
    }

    private void payment(String vendorKey, Contract contract, Procurement procurement, String invoice,
                         double amount, LocalDate date, String reference, String description) {
        payment(vendorByKey.get(vendorKey), contract, procurement, invoice, amount, date, reference, description);
    }

    private void payment(Vendor vendor, Contract contract, Procurement procurement, String invoice,
                         double amount, LocalDate date, String reference, String description) {
        Payment p = new Payment();
        p.setVendor(vendor);
        p.setContract(contract);
        p.setProcurement(procurement);
        p.setInvoiceNumber(invoice);
        p.setAmount(BigDecimal.valueOf(amount).setScale(4, java.math.RoundingMode.HALF_UP));
        p.setCurrency("USD");
        p.setPaymentDate(date);
        p.setStatus(DomainEnums.PaymentStatus.PAID);
        p.setReference(reference);
        p.setDescription(description);
        payments.save(p);
    }

    private void seedAudit() {
        AuditCase c1 = auditCase("AUD-2026-001", "Procurement compliance review - Health",
                "DOH", DomainEnums.AuditCaseStatus.IN_PROGRESS, LocalDate.of(2026, 4, 5),
                "Daniel Mensah", "Review of medical equipment procurement documentation");
        finding(c1, "Documentation gap", DomainEnums.FindingSeverity.HIGH,
                "Bid evaluation sheets were incomplete for two bidders.",
                "Retain complete evaluation documentation for every bid.", 250_000);
        finding(c1, "Segregation of duties", DomainEnums.FindingSeverity.MEDIUM,
                "The same officer approved payment and recorded receipt for three invoices.",
                "Enforce segregation of duties in the payment workflow.", 90_000);

        AuditCase c2 = auditCase("AUD-2026-002", "Expenditure documentation review - Transport",
                "DOT", DomainEnums.AuditCaseStatus.OPEN, LocalDate.of(2026, 7, 18),
                "Priya Nair", "Review of variation orders on the northern highway project");
        finding(c2, "Variation order approval", DomainEnums.FindingSeverity.HIGH,
                "An emergency variation order was approved without a second signature.",
                "Require dual approval for variation orders above threshold.", 1_800_000);

        AuditCase c3 = auditCase("AUD-2025-003", "Year-end payroll controls - Education",
                "DOE", DomainEnums.AuditCaseStatus.CLOSED, LocalDate.of(2025, 11, 2),
                "Daniel Mensah", "Routine payroll control testing");
        finding(c3, "Timely reconciliation", DomainEnums.FindingSeverity.LOW,
                "Payroll reconciliation was completed four days after the target date.",
                "Maintain reconciliation calendar and reminders.", 0);
    }

    private AuditCase auditCase(String number, String title, String deptCode, DomainEnums.AuditCaseStatus status,
                                LocalDate opened, String auditor, String summary) {
        AuditCase c = new AuditCase();
        c.setCaseNumber(number);
        c.setTitle(title);
        c.setDepartment(deptByCode.get(deptCode));
        c.setStatus(status);
        c.setOpenedDate(opened);
        c.setLeadAuditor(auditor);
        c.setSummary(summary);
        if (status == DomainEnums.AuditCaseStatus.CLOSED) {
            c.setClosedDate(opened.plusDays(45));
        }
        return auditCases.save(c);
    }

    private void finding(AuditCase c, String type, DomainEnums.FindingSeverity severity, String description,
                         String recommendation, double amountAtRisk) {
        AuditFinding f = new AuditFinding();
        f.setAuditCase(c);
        f.setFindingType(type);
        f.setSeverity(severity);
        f.setDescription(description);
        f.setRecommendation(recommendation);
        f.setStatus(severity == DomainEnums.FindingSeverity.LOW
                ? DomainEnums.FindingStatus.RESOLVED : DomainEnums.FindingStatus.OPEN);
        f.setAmountAtRisk(BigDecimal.valueOf(amountAtRisk).setScale(4, java.math.RoundingMode.HALF_UP));
        f.setCreatedDate(LocalDate.now().minusDays(30));
        findings.save(f);
    }

    private void seedReports(Map<String, Budget> b2026) {
        report("FY2026 Q2 Budget Execution Summary", DomainEnums.ReportType.BUDGET_SUMMARY, "2026-Q2",
                "Aggregated budget execution summary for the second quarter of fiscal year 2026.",
                true, b2026.get("DOF"), "reports/fy2026-q2-budget-summary.pdf");
        report("FY2026 Public Procurement Snapshot", DomainEnums.ReportType.PROCUREMENT_SUMMARY, "2026-Q3",
                "Summary of published tenders, awards and procurement performance indicators.",
                true, null, "reports/fy2026-q3-procurement-snapshot.pdf");
        report("Project Progress Report - Q3 2026", DomainEnums.ReportType.PROJECT_STATUS, "2026-Q3",
                "Progress and cost variance for publicly visible infrastructure projects.",
                true, null, "reports/fy2026-q3-project-progress.pdf");
        report("FY2025 Annual Financial Transparency Report", DomainEnums.ReportType.ANNUAL_REPORT, "2025",
                "Annual public transparency report covering fiscal year 2025.",
                true, null, "reports/fy2025-annual-transparency.pdf");
        report("Internal Treasury Liquidity Note", DomainEnums.ReportType.EXPENDITURE_SUMMARY, "2026-Q3",
                "Internal working note - not for public release.",
                false, null, "internal/treasury-liquidity-note.pdf");
    }

    private void report(String title, DomainEnums.ReportType type, String period, String summary,
                        boolean visible, Budget budget, String ref) {
        PublicReport r = new PublicReport();
        r.setTitle(title);
        r.setReportType(type);
        r.setPeriod(period);
        r.setSummary(summary);
        r.setPublicVisible(visible);
        r.setBudget(budget);
        r.setDocumentRef(ref);
        r.setPublishedBy("admin");
        if (visible) {
            r.setPublishedAt(Instant.now().minusSeconds(86400L * 15));
        }
        reports.save(r);
    }

    private void seedAuditLogs() {
        log("seed", "SEED_DATASET", "System", null, "Loaded synthetic demonstration dataset");
        log("admin", "APPROVE", "Budget", "1", "Approved initial departmental budgets");
        log("procurement", "AWARD", "Tender", "TND-2026-001", "Awarded highway tender to Meridian Construction");
        log("auditor", "OPEN_CASE", "AuditCase", "AUD-2026-001", "Opened procurement compliance review");
        log("admin", "PUBLISH", "PublicReport", "1", "Published FY2026 Q2 budget execution summary");
    }

    private void log(String actor, String action, String type, String id, String details) {
        AuditLog log = new AuditLog();
        log.setActor(actor);
        log.setAction(action);
        log.setEntityType(type);
        log.setEntityId(id);
        log.setDetails(details);
        log.setIpAddress("127.0.0.1");
        auditLogs.save(log);
    }
}
