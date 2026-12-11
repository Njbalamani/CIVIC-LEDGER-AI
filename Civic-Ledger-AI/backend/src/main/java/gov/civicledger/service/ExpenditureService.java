package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ExpenditureService {

    private final ExpenditureRepository expenditures;
    private final GovernmentDepartmentRepository departments;
    private final FiscalYearRepository fiscalYears;
    private final BudgetAllocationRepository allocations;
    private final VendorRepository vendors;
    private final PublicProjectRepository projects;
    private final AuditTrailService audit;

    public ExpenditureService(ExpenditureRepository expenditures, GovernmentDepartmentRepository departments,
                              FiscalYearRepository fiscalYears, BudgetAllocationRepository allocations,
                              VendorRepository vendors, PublicProjectRepository projects, AuditTrailService audit) {
        this.expenditures = expenditures;
        this.departments = departments;
        this.fiscalYears = fiscalYears;
        this.allocations = allocations;
        this.vendors = vendors;
        this.projects = projects;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.ExpenditureView> list(Long fiscalYearId, Long departmentId, Long projectId) {
        List<Expenditure> result;
        if (projectId != null) {
            result = expenditures.findByProjectIdOrderByExpenditureDateDesc(projectId);
        } else if (departmentId != null) {
            result = expenditures.findByDepartmentIdOrderByExpenditureDateDesc(departmentId);
        } else if (fiscalYearId != null) {
            result = expenditures.findByFiscalYearIdOrderByExpenditureDateDesc(fiscalYearId);
        } else {
            result = expenditures.findTop300ByOrderByExpenditureDateDesc();
        }
        return result.stream().map(this::view).toList();
    }

    @Transactional
    public FinanceDtos.ExpenditureView create(FinanceDtos.CreateExpenditureRequest req, String actor) {
        GovernmentDepartment dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        FiscalYear fy = fiscalYears.findById(req.fiscalYearId())
                .orElseThrow(() -> new NotFoundException("Fiscal year not found"));
        Vendor vendor = req.vendorId() == null ? null : vendors.findById(req.vendorId())
                .orElseThrow(() -> new NotFoundException("Vendor not found"));
        PublicProject project = req.projectId() == null ? null : projects.findById(req.projectId())
                .orElseThrow(() -> new NotFoundException("Project not found"));

        BudgetAllocation allocation = null;
        if (req.budgetAllocationId() != null) {
            allocation = allocations.findById(req.budgetAllocationId())
                    .orElseThrow(() -> new NotFoundException("Budget allocation not found"));
            if (!allocation.getBudget().getDepartment().getId().equals(dept.getId())) {
                throw new IllegalArgumentException("Allocation belongs to a different department");
            }
            if (!allocation.getBudget().getFiscalYear().getId().equals(fy.getId())) {
                throw new IllegalArgumentException("Allocation belongs to a different fiscal year");
            }
            if (req.amount().compareTo(allocation.getAllocatedAmount()) > 0) {
                throw new IllegalArgumentException("Expenditure exceeds the allocation amount");
            }
        }

        Expenditure e = new Expenditure();
        e.setDepartment(dept);
        e.setFiscalYear(fy);
        e.setBudgetAllocation(allocation);
        e.setVendor(vendor);
        e.setProject(project);
        e.setCategory(req.category());
        e.setAmount(Money.amount(req.amount()));
        e.setExpenditureDate(req.expenditureDate());
        e.setDescription(req.description());
        e.setInvoiceReference(req.invoiceReference());
        e.setPaymentReference(req.paymentReference());
        e.setStatus(req.status() == null ? DomainEnums.ExpenditureStatus.PAID : req.status());
        e.setCreatedBy(actor);
        expenditures.save(e);

        if (project != null) {
            BigDecimal total = expenditures.sumForProject(project.getId());
            project.setCurrentExpenditure(Money.amount(total));
        }

        audit.record(actor, "CREATE", "Expenditure", e.getId(),
                "Recorded expenditure " + e.getAmount() + " for " + dept.getName());
        return view(e);
    }

    private FinanceDtos.ExpenditureView view(Expenditure e) {
        BudgetAllocation a = e.getBudgetAllocation();
        return new FinanceDtos.ExpenditureView(
                e.getId(),
                e.getDepartment().getId(), e.getDepartment().getName(),
                e.getFiscalYear().getId(), e.getFiscalYear().getYear(),
                a == null ? null : a.getId(), a == null ? null : a.getProgramName(),
                e.getVendor() == null ? null : e.getVendor().getId(),
                e.getVendor() == null ? null : e.getVendor().getName(),
                e.getProject() == null ? null : e.getProject().getId(),
                e.getProject() == null ? null : e.getProject().getName(),
                e.getCategory().name(), Money.amount(e.getAmount()), e.getExpenditureDate(),
                e.getDescription(), e.getInvoiceReference(), e.getPaymentReference(),
                e.getStatus().name(), e.getCreatedBy());
    }
}
