package gov.civicledger.web;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.dto.AuditDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class AuditController {

    private final AuditService service;
    private final CurrentUser currentUser;

    public AuditController(AuditService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/audit-cases")
    public List<AuditDtos.AuditCaseView> cases() {
        return service.listCases();
    }

    @GetMapping("/api/audit-cases/{id}")
    public AuditDtos.AuditCaseDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/api/audit-cases")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public AuditDtos.AuditCaseView createCase(@Valid @RequestBody AuditDtos.CreateAuditCaseRequest req) {
        return service.createCase(req, currentUser.username());
    }

    @PostMapping("/api/audit-cases/{id}/findings")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public AuditDtos.AuditFindingView addFinding(@PathVariable Long id,
                                                 @Valid @RequestBody AuditDtos.CreateFindingRequest req) {
        return service.addFinding(id, req, currentUser.username());
    }

    @PatchMapping("/api/findings/{id}/status")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public AuditDtos.AuditFindingView updateFinding(@PathVariable Long id,
                                                    @RequestParam DomainEnums.FindingStatus status) {
        return service.updateFindingStatus(id, status, currentUser.username());
    }

    @PostMapping("/api/audit-cases/{id}/close")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public AuditDtos.AuditCaseView closeCase(@PathVariable Long id) {
        return service.closeCase(id, currentUser.username());
    }

    @GetMapping("/api/audit-log")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public List<AuditDtos.AuditLogView> auditLog() {
        return service.auditLog();
    }
}
