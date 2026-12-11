package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final VendorRepository vendors;
    private final ContractRepository contracts;
    private final ProcurementRepository procurements;
    private final AuditTrailService audit;

    public PaymentService(PaymentRepository payments, VendorRepository vendors, ContractRepository contracts,
                          ProcurementRepository procurements, AuditTrailService audit) {
        this.payments = payments;
        this.vendors = vendors;
        this.contracts = contracts;
        this.procurements = procurements;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.PaymentView> list() {
        return payments.findTop300ByOrderByPaymentDateDesc().stream().map(this::view).toList();
    }

    @Transactional
    public FinanceDtos.PaymentView create(FinanceDtos.CreatePaymentRequest req, String actor) {
        Vendor vendor = vendors.findById(req.vendorId())
                .orElseThrow(() -> new NotFoundException("Vendor not found"));
        Contract contract = null;
        if (req.contractId() != null) {
            contract = contracts.findById(req.contractId())
                    .orElseThrow(() -> new NotFoundException("Contract not found"));
            if (!contract.getVendor().getId().equals(vendor.getId())) {
                throw new IllegalArgumentException("Contract belongs to a different vendor");
            }
        }
        Procurement procurement = null;
        if (req.procurementId() != null) {
            procurement = procurements.findById(req.procurementId())
                    .orElseThrow(() -> new NotFoundException("Procurement not found"));
        }
        Payment p = new Payment();
        p.setVendor(vendor);
        p.setContract(contract);
        p.setProcurement(procurement);
        p.setInvoiceNumber(req.invoiceNumber());
        p.setAmount(Money.amount(req.amount()));
        p.setCurrency(req.currency().toUpperCase());
        p.setPaymentDate(req.paymentDate());
        p.setStatus(DomainEnums.PaymentStatus.PAID);
        p.setReference(req.reference());
        p.setDescription(req.description());
        payments.save(p);
        audit.record(actor, "CREATE", "Payment", p.getId(),
                "Payment " + p.getAmount() + " to " + vendor.getName());
        return view(p);
    }

    private FinanceDtos.PaymentView view(Payment p) {
        return new FinanceDtos.PaymentView(p.getId(), p.getVendor().getId(), p.getVendor().getName(),
                p.getContract() == null ? null : p.getContract().getId(), p.getInvoiceNumber(),
                Money.amount(p.getAmount()), p.getCurrency(), p.getPaymentDate(), p.getStatus().name(),
                p.getReference(), p.getDescription());
    }
}
