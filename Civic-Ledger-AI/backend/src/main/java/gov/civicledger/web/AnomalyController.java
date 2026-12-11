package gov.civicledger.web;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.dto.AlertDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.AnomalyService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/anomalies")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class AnomalyController {

    private final AnomalyService service;
    private final CurrentUser currentUser;

    public AnomalyController(AnomalyService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<AlertDtos.AlertView> list(@RequestParam(required = false) DomainEnums.AlertStatus status) {
        return service.list(status);
    }

    @GetMapping("/{id}")
    public AlertDtos.AlertDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/detect")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR')")
    public AlertDtos.DetectionResult detect(@RequestParam(required = false) Integer year) {
        return service.detect(year, currentUser.username());
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','AUDITOR','PROCUREMENT_OFFICER')")
    public AlertDtos.AlertDetail review(@PathVariable Long id,
                                        @Valid @RequestBody AlertDtos.ReviewRequest req) {
        return service.review(id, req, currentUser.username());
    }

    @GetMapping("/models")
    public List<AlertDtos.ModelInfo> models() {
        return service.models();
    }
}
