package gov.civicledger.service;

import gov.civicledger.domain.Vendor;
import gov.civicledger.dto.FinanceDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.VendorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VendorService {

    private final VendorRepository vendors;
    private final AuditTrailService audit;

    public VendorService(VendorRepository vendors, AuditTrailService audit) {
        this.vendors = vendors;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.VendorView> list(String query) {
        List<Vendor> result = (query == null || query.isBlank())
                ? vendors.findAllByOrderByNameAsc()
                : vendors.findByNameContainingIgnoreCaseOrderByNameAsc(query);
        return result.stream().map(this::view).toList();
    }

    @Transactional
    public FinanceDtos.VendorView create(FinanceDtos.CreateVendorRequest req, String actor) {
        vendors.findByRegistrationNumber(req.registrationNumber()).ifPresent(v -> {
            throw new IllegalArgumentException("A vendor with this registration number already exists");
        });
        Vendor v = new Vendor();
        v.setName(req.name());
        v.setRegistrationNumber(req.registrationNumber());
        v.setTaxId(req.taxId());
        v.setCategory(req.category());
        v.setContactEmail(req.contactEmail());
        v.setPhone(req.phone());
        v.setAddress(req.address());
        v.setQualified(Boolean.TRUE.equals(req.qualified()));
        v.setQualificationNotes(req.qualificationNotes());
        v.setRiskRating("UNASSESSED");
        vendors.save(v);
        audit.record(actor, "CREATE", "Vendor", v.getId(), "Registered vendor " + v.getName());
        return view(v);
    }

    @Transactional
    public FinanceDtos.VendorView updateQualification(Long id, FinanceDtos.UpdateVendorQualificationRequest req,
                                                      String actor) {
        Vendor v = vendors.findById(id).orElseThrow(() -> new NotFoundException("Vendor not found"));
        v.setQualified(req.qualified());
        if (req.qualificationNotes() != null) {
            v.setQualificationNotes(req.qualificationNotes());
        }
        if (req.riskRating() != null) {
            v.setRiskRating(req.riskRating());
        }
        audit.record(actor, "UPDATE_QUALIFICATION", "Vendor", id,
                "Set qualified=" + req.qualified() + " risk=" + v.getRiskRating());
        return view(v);
    }

    private FinanceDtos.VendorView view(Vendor v) {
        return new FinanceDtos.VendorView(v.getId(), v.getName(), v.getRegistrationNumber(), v.getTaxId(),
                v.getCategory().name(), v.getContactEmail(), v.getPhone(), v.getAddress(), v.isQualified(),
                v.getQualificationNotes(), v.getRiskRating(), v.isActive(), v.getCreatedAt());
    }
}
