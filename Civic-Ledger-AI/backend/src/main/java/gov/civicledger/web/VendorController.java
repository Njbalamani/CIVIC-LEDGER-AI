package gov.civicledger.web;

import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.VendorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendors")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class VendorController {

    private final VendorService service;
    private final CurrentUser currentUser;

    public VendorController(VendorService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<FinanceDtos.VendorView> list(@RequestParam(required = false) String q) {
        return service.list(q);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public FinanceDtos.VendorView create(@Valid @RequestBody FinanceDtos.CreateVendorRequest req) {
        return service.create(req, currentUser.username());
    }

    @PutMapping("/{id}/qualification")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public FinanceDtos.VendorView qualify(@PathVariable Long id,
                                          @Valid @RequestBody FinanceDtos.UpdateVendorQualificationRequest req) {
        return service.updateQualification(id, req, currentUser.username());
    }
}
