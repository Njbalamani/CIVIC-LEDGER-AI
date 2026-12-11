package gov.civicledger.web;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.dto.ProcurementDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.ProcurementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('FINANCE_ADMIN','DEPARTMENT_OFFICER','PROCUREMENT_OFFICER','AUDITOR')")
public class ProcurementController {

    private final ProcurementService service;
    private final CurrentUser currentUser;

    public ProcurementController(ProcurementService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/procurements")
    public List<ProcurementDtos.ProcurementView> procurements(
            @RequestParam(required = false) DomainEnums.ProcurementStatus status,
            @RequestParam(required = false) Long departmentId) {
        return service.listProcurements(status, departmentId);
    }

    @PostMapping("/api/procurements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.ProcurementView createProcurement(
            @Valid @RequestBody ProcurementDtos.CreateProcurementRequest req) {
        return service.createProcurement(req, currentUser.username());
    }

    @PatchMapping("/api/procurements/{id}/status")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.ProcurementView updateProcurementStatus(
            @PathVariable Long id, @RequestParam DomainEnums.ProcurementStatus status) {
        return service.updateProcurementStatus(id, status, currentUser.username());
    }

    @GetMapping("/api/tenders")
    public List<ProcurementDtos.TenderView> tenders() {
        return service.listTenders();
    }

    @GetMapping("/api/tenders/{id}")
    public ProcurementDtos.TenderView tender(@PathVariable Long id) {
        return service.getTender(id);
    }

    @PostMapping("/api/tenders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.TenderView createTender(@Valid @RequestBody ProcurementDtos.CreateTenderRequest req) {
        return service.createTender(req, currentUser.username());
    }

    @PostMapping("/api/tenders/{id}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.BidView submitBid(@PathVariable Long id,
                                             @Valid @RequestBody ProcurementDtos.CreateBidRequest req) {
        return service.submitBid(id, req, currentUser.username());
    }

    @PostMapping("/api/tenders/{id}/bids/{bidId}/evaluate")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.TenderView evaluate(@PathVariable Long id, @PathVariable Long bidId,
                                               @RequestParam DomainEnums.BidStatus status,
                                               @RequestParam(required = false) BigDecimal technicalScore,
                                               @RequestParam(required = false) BigDecimal financialScore) {
        return service.evaluateBid(id, bidId, status, technicalScore, financialScore, currentUser.username());
    }

    @PostMapping("/api/tenders/{id}/award")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.TenderView award(@PathVariable Long id,
                                            @Valid @RequestBody ProcurementDtos.AwardRequest req) {
        return service.awardTender(id, req.bidId(), currentUser.username());
    }

    @GetMapping("/api/contracts")
    public List<ProcurementDtos.ContractView> contracts() {
        return service.listContracts();
    }

    @PostMapping("/api/contracts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.ContractView createContract(@Valid @RequestBody ProcurementDtos.CreateContractRequest req) {
        return service.createContract(req, currentUser.username());
    }

    @PatchMapping("/api/contracts/{id}/status")
    @PreAuthorize("hasAnyRole('FINANCE_ADMIN','PROCUREMENT_OFFICER')")
    public ProcurementDtos.ContractView updateContractStatus(@PathVariable Long id,
                                                             @RequestParam DomainEnums.ContractStatus status) {
        return service.updateContractStatus(id, status, currentUser.username());
    }
}
