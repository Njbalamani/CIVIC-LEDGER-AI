package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.BudgetDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class BudgetService {

    private final GovernmentDepartmentRepository departments;
    private final FiscalYearRepository fiscalYears;
    private final BudgetRepository budgets;
    private final BudgetAllocationRepository allocations;
    private final BudgetRevisionRepository revisions;
    private final ExpenditureRepository expenditures;
    private final AuditTrailService audit;

    public BudgetService(GovernmentDepartmentRepository departments, FiscalYearRepository fiscalYears,
                         BudgetRepository budgets, BudgetAllocationRepository allocations,
                         BudgetRevisionRepository revisions, ExpenditureRepository expenditures,
                         AuditTrailService audit) {
        this.departments = departments;
        this.fiscalYears = fiscalYears;
        this.budgets = budgets;
        this.allocations = allocations;
        this.revisions = revisions;
        this.expenditures = expenditures;
        this.audit = audit;
    }

    // ---------- Departments ----------

    @Transactional(readOnly = true)
    public List<BudgetDtos.DepartmentView> listDepartments() {
        return departments.findAllByOrderByNameAsc().stream().map(this::view).toList();
    }

    @Transactional
    public BudgetDtos.DepartmentView createDepartment(BudgetDtos.CreateDepartmentRequest req, String actor) {
        if (departments.existsByCode(req.code())) {
            throw new IllegalArgumentException("Department code already exists");
        }
        GovernmentDepartment d = new GovernmentDepartment();
        d.setCode(req.code());
        d.setName(req.name());
        d.setDescription(req.description());
        d.setContactEmail(req.contactEmail());
        departments.save(d);
        audit.record(actor, "CREATE", "GovernmentDepartment", d.getId(), "Created department " + d.getCode());
        return view(d);
    }

    // ---------- Fiscal years ----------

    @Transactional(readOnly = true)
    public List<BudgetDtos.FiscalYearView> listFiscalYears() {
        return fiscalYears.findAllByOrderByYearDesc().stream().map(this::view).toList();
    }

    @Transactional
    public BudgetDtos.FiscalYearView createFiscalYear(BudgetDtos.CreateFiscalYearRequest req, String actor) {
        if (req.startDate().isAfter(req.endDate())) {
            throw new IllegalArgumentException("Start date must be before end date");
        }
        fiscalYears.findByYear(req.year()).ifPresent(f -> {
            throw new IllegalArgumentException("Fiscal year already exists");
        });
        FiscalYear fy = new FiscalYear();
        fy.setYear(req.year());
        fy.setName(req.name());
        fy.setStartDate(req.startDate());
        fy.setEndDate(req.endDate());
        fiscalYears.save(fy);
        audit.record(actor, "CREATE", "FiscalYear", fy.getId(), "Created fiscal year " + fy.getYear());
        return view(fy);
    }

    // ---------- Budgets ----------

    @Transactional(readOnly = true)
    public List<BudgetDtos.BudgetView> listBudgets(Long fiscalYearId) {
        List<Budget> result = fiscalYearId == null
                ? budgets.findAll().stream()
                    .sorted(Comparator.comparing((Budget b) -> b.getFiscalYear().getYear()).reversed()
                            .thenComparing(b -> b.getDepartment().getName())).toList()
                : budgets.findByFiscalYearIdOrderByDepartmentNameAsc(fiscalYearId);
        return result.stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public BudgetDtos.BudgetView getBudget(Long id) {
        return view(require(id));
    }

    @Transactional
    public BudgetDtos.BudgetView createBudget(BudgetDtos.CreateBudgetRequest req, String actor) {
        FiscalYear fy = fiscalYears.findById(req.fiscalYearId())
                .orElseThrow(() -> new NotFoundException("Fiscal year not found"));
        GovernmentDepartment dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        budgets.findByFiscalYearIdAndDepartmentId(fy.getId(), dept.getId()).ifPresent(b -> {
            throw new IllegalArgumentException("A budget already exists for this department and fiscal year");
        });
        Budget b = new Budget();
        b.setFiscalYear(fy);
        b.setDepartment(dept);
        b.setTitle(req.title());
        b.setTotalAmount(Money.amount(req.totalAmount()));
        b.setNotes(req.notes());
        b.setCreatedBy(actor);
        budgets.save(b);
        audit.record(actor, "CREATE", "Budget", b.getId(),
                "Created budget " + b.getTitle() + " with total " + b.getTotalAmount());
        return view(b);
    }

    @Transactional
    public BudgetDtos.BudgetView submitBudget(Long id, String actor) {
        Budget b = require(id);
        if (b.getStatus() != DomainEnums.BudgetStatus.DRAFT) {
            throw new IllegalStateException("Only draft budgets can be submitted for approval");
        }
        BigDecimal allocated = allocations.sumAllocatedForBudget(id);
        if (allocated.compareTo(b.getTotalAmount()) > 0) {
            throw new IllegalStateException("Allocations exceed the total budget amount");
        }
        b.setStatus(DomainEnums.BudgetStatus.PENDING_APPROVAL);
        audit.record(actor, "SUBMIT", "Budget", id, "Submitted budget for approval");
        return view(b);
    }

    @Transactional
    public BudgetDtos.BudgetView approveBudget(Long id, String actor) {
        Budget b = require(id);
        if (b.getStatus() != DomainEnums.BudgetStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Only budgets pending approval can be approved");
        }
        b.setStatus(DomainEnums.BudgetStatus.APPROVED);
        b.setApprovedBy(actor);
        b.setApprovedAt(Instant.now());
        audit.record(actor, "APPROVE", "Budget", id, "Approved budget total " + b.getTotalAmount());
        return view(b);
    }

    @Transactional
    public BudgetDtos.BudgetView rejectBudget(Long id, String actor) {
        Budget b = require(id);
        if (b.getStatus() != DomainEnums.BudgetStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Only budgets pending approval can be rejected");
        }
        b.setStatus(DomainEnums.BudgetStatus.REJECTED);
        audit.record(actor, "REJECT", "Budget", id, "Rejected budget");
        return view(b);
    }

    @Transactional
    public BudgetDtos.AllocationView addAllocation(Long budgetId, BudgetDtos.CreateAllocationRequest req, String actor) {
        Budget b = require(budgetId);
        if (b.getStatus() != DomainEnums.BudgetStatus.DRAFT) {
            throw new IllegalStateException("Allocations can only be changed on draft budgets");
        }
        BigDecimal existing = allocations.sumAllocatedForBudget(budgetId);
        BigDecimal projected = existing.add(req.allocatedAmount());
        if (projected.compareTo(b.getTotalAmount()) > 0) {
            throw new IllegalStateException("Allocation would exceed the budget total");
        }
        BudgetAllocation a = new BudgetAllocation();
        a.setBudget(b);
        a.setProgramName(req.programName());
        a.setCategory(req.category());
        a.setAllocatedAmount(Money.amount(req.allocatedAmount()));
        a.setDescription(req.description());
        allocations.save(a);
        audit.record(actor, "CREATE", "BudgetAllocation", a.getId(),
                "Allocated " + a.getAllocatedAmount() + " to " + a.getProgramName());
        return view(a);
    }

    @Transactional
    public BudgetDtos.RevisionView requestRevision(Long budgetId, BudgetDtos.RevisionRequest req, String actor) {
        Budget b = require(budgetId);
        if (b.getStatus() == DomainEnums.BudgetStatus.DRAFT) {
            throw new IllegalStateException("Submit and approve the budget before requesting a revision");
        }
        int next = revisions.findByBudgetIdOrderByRevisionNumberDesc(budgetId).stream()
                .findFirst().map(r -> r.getRevisionNumber() + 1).orElse(1);
        BudgetRevision r = new BudgetRevision();
        r.setBudget(b);
        r.setRevisionNumber(next);
        r.setPreviousAmount(Money.amount(b.getTotalAmount()));
        r.setNewAmount(Money.amount(req.newAmount()));
        r.setReason(req.reason());
        r.setRequestedBy(actor);
        revisions.save(r);
        audit.record(actor, "REQUEST_REVISION", "Budget", budgetId,
                "Requested revision " + next + " to " + r.getNewAmount());
        return view(r);
    }

    @Transactional
    public BudgetDtos.RevisionView decideRevision(Long budgetId, Long revisionId, boolean approve, String actor) {
        Budget b = require(budgetId);
        BudgetRevision r = revisions.findById(revisionId)
                .orElseThrow(() -> new NotFoundException("Revision not found"));
        if (!r.getBudget().getId().equals(budgetId)) {
            throw new IllegalArgumentException("Revision does not belong to this budget");
        }
        if (r.getStatus() != DomainEnums.RevisionStatus.PENDING) {
            throw new IllegalStateException("Revision already decided");
        }
        if (approve) {
            r.setStatus(DomainEnums.RevisionStatus.APPROVED);
            r.setApprovedBy(actor);
            r.setDecidedAt(Instant.now());
            b.setTotalAmount(r.getNewAmount());
            b.setVersion(b.getVersion() + 1);
            b.setStatus(DomainEnums.BudgetStatus.REVISED);
            audit.record(actor, "APPROVE_REVISION", "Budget", budgetId,
                    "Applied revision " + r.getRevisionNumber() + " new total " + r.getNewAmount());
        } else {
            r.setStatus(DomainEnums.RevisionStatus.REJECTED);
            r.setDecidedAt(Instant.now());
            audit.record(actor, "REJECT_REVISION", "Budget", budgetId,
                    "Rejected revision " + r.getRevisionNumber());
        }
        return view(r);
    }

    @Transactional(readOnly = true)
    public List<BudgetDtos.RevisionView> listRevisions(Long budgetId) {
        require(budgetId);
        return revisions.findByBudgetIdOrderByRevisionNumberDesc(budgetId).stream().map(this::view).toList();
    }

    private Budget require(Long id) {
        return budgets.findById(id).orElseThrow(() -> new NotFoundException("Budget not found"));
    }

    private BudgetDtos.DepartmentView view(GovernmentDepartment d) {
        return new BudgetDtos.DepartmentView(d.getId(), d.getCode(), d.getName(),
                d.getDescription(), d.getContactEmail(), d.isActive());
    }

    private BudgetDtos.FiscalYearView view(FiscalYear fy) {
        return new BudgetDtos.FiscalYearView(fy.getId(), fy.getYear(), fy.getName(),
                fy.getStartDate(), fy.getEndDate(), fy.getStatus());
    }

    private BudgetDtos.AllocationView view(BudgetAllocation a) {
        return new BudgetDtos.AllocationView(a.getId(), a.getProgramName(), a.getCategory().name(),
                a.getAllocatedAmount(), a.getDescription());
    }

    private BudgetDtos.RevisionView view(BudgetRevision r) {
        return new BudgetDtos.RevisionView(r.getId(), r.getRevisionNumber(), r.getPreviousAmount(),
                r.getNewAmount(), r.getReason(), r.getStatus().name(), r.getRequestedBy(),
                r.getApprovedBy(), r.getCreatedAt(), r.getDecidedAt());
    }

    private BudgetDtos.BudgetView view(Budget b) {
        BigDecimal spent = expenditures.sumForDepartmentYear(b.getFiscalYear().getYear(),
                b.getDepartment().getId());
        BigDecimal allocated = allocations.sumAllocatedForBudget(b.getId());
        List<BudgetDtos.AllocationView> items = allocations
                .findByBudgetIdOrderByProgramNameAsc(b.getId()).stream().map(this::view).toList();
        return new BudgetDtos.BudgetView(b.getId(), b.getFiscalYear().getId(), b.getFiscalYear().getYear(),
                b.getDepartment().getId(), b.getDepartment().getName(), b.getTitle(),
                b.getStatus().name(), Money.amount(b.getTotalAmount()), Money.amount(allocated),
                Money.amount(spent), Money.percent(spent, b.getTotalAmount()), b.getVersion(),
                b.getNotes(), b.getCreatedBy(), b.getApprovedBy(), b.getApprovedAt(), b.getUpdatedAt(), items);
    }
}
