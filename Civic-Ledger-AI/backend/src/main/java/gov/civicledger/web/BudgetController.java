package gov.civicledger.web;

import gov.civicledger.dto.BudgetDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class BudgetController {

    private final BudgetService service;
    private final CurrentUser currentUser;

    public BudgetController(BudgetService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/departments")
    public List<BudgetDtos.DepartmentView> departments() {
        return service.listDepartments();
    }

    @PostMapping("/api/departments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public BudgetDtos.DepartmentView createDepartment(@Valid @RequestBody BudgetDtos.CreateDepartmentRequest req) {
        return service.createDepartment(req, currentUser.username());
    }

    @GetMapping("/api/fiscal-years")
    public List<BudgetDtos.FiscalYearView> fiscalYears() {
        return service.listFiscalYears();
    }

    @PostMapping("/api/fiscal-years")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public BudgetDtos.FiscalYearView createFiscalYear(@Valid @RequestBody BudgetDtos.CreateFiscalYearRequest req) {
        return service.createFiscalYear(req, currentUser.username());
    }

    @GetMapping("/api/budgets")
    public List<BudgetDtos.BudgetView> budgets(@RequestParam(required = false) Long fiscalYearId) {
        return service.listBudgets(fiscalYearId);
    }

    @GetMapping("/api/budgets/{id}")
    public BudgetDtos.BudgetView budget(@PathVariable Long id) {
        return service.getBudget(id);
    }

    @PostMapping("/api/budgets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public BudgetDtos.BudgetView createBudget(@Valid @RequestBody BudgetDtos.CreateBudgetRequest req) {
        return service.createBudget(req, currentUser.username());
    }

    @PostMapping("/api/budgets/{id}/submit")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public BudgetDtos.BudgetView submit(@PathVariable Long id) {
        return service.submitBudget(id, currentUser.username());
    }

    @PostMapping("/api/budgets/{id}/approve")
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public BudgetDtos.BudgetView approve(@PathVariable Long id) {
        return service.approveBudget(id, currentUser.username());
    }

    @PostMapping("/api/budgets/{id}/reject")
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public BudgetDtos.BudgetView reject(@PathVariable Long id) {
        return service.rejectBudget(id, currentUser.username());
    }

    @PostMapping("/api/budgets/{id}/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public BudgetDtos.AllocationView addAllocation(@PathVariable Long id,
                                                   @Valid @RequestBody BudgetDtos.CreateAllocationRequest req) {
        return service.addAllocation(id, req, currentUser.username());
    }

    @GetMapping("/api/budgets/{id}/revisions")
    public List<BudgetDtos.RevisionView> revisions(@PathVariable Long id) {
        return service.listRevisions(id);
    }

    @PostMapping("/api/budgets/{id}/revisions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public BudgetDtos.RevisionView requestRevision(@PathVariable Long id,
                                                   @Valid @RequestBody BudgetDtos.RevisionRequest req) {
        return service.requestRevision(id, req, currentUser.username());
    }

    @PostMapping("/api/budgets/{id}/revisions/{revisionId}/decision")
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public BudgetDtos.RevisionView decideRevision(@PathVariable Long id, @PathVariable Long revisionId,
                                                  @RequestParam boolean approve) {
        return service.decideRevision(id, revisionId, approve, currentUser.username());
    }
}
