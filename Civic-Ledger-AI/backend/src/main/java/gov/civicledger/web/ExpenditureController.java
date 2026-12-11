package gov.civicledger.web;

import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.ExpenditureService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expenditures")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class ExpenditureController {

    private final ExpenditureService service;
    private final CurrentUser currentUser;

    public ExpenditureController(ExpenditureService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<FinanceDtos.ExpenditureView> list(@RequestParam(required = false) Long fiscalYearId,
                                                  @RequestParam(required = false) Long departmentId,
                                                  @RequestParam(required = false) Long projectId) {
        return service.list(fiscalYearId, departmentId, projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public FinanceDtos.ExpenditureView create(@Valid @RequestBody FinanceDtos.CreateExpenditureRequest req) {
        return service.create(req, currentUser.username());
    }
}
