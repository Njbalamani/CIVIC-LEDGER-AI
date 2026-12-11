package gov.civicledger.web;

import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class PaymentController {

    private final PaymentService service;
    private final CurrentUser currentUser;

    public PaymentController(PaymentService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<FinanceDtos.PaymentView> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER')")
    public FinanceDtos.PaymentView create(@Valid @RequestBody FinanceDtos.CreatePaymentRequest req) {
        return service.create(req, currentUser.username());
    }
}
