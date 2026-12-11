package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.ProcurementDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class ProcurementService {

    private final ProcurementRepository procurements;
    private final TenderRepository tenders;
    private final BidRepository bids;
    private final ContractRepository contracts;
    private final VendorRepository vendors;
    private final GovernmentDepartmentRepository departments;
    private final BudgetRepository budgets;
    private final AuditTrailService audit;

    public ProcurementService(ProcurementRepository procurements, TenderRepository tenders,
                              BidRepository bids, ContractRepository contracts, VendorRepository vendors,
                              GovernmentDepartmentRepository departments, BudgetRepository budgets,
                              AuditTrailService audit) {
        this.procurements = procurements;
        this.tenders = tenders;
        this.bids = bids;
        this.contracts = contracts;
        this.vendors = vendors;
        this.departments = departments;
        this.budgets = budgets;
        this.audit = audit;
    }

    // ---------- Procurement ----------

    @Transactional(readOnly = true)
    public List<ProcurementDtos.ProcurementView> listProcurements(DomainEnums.ProcurementStatus status,
                                                                   Long departmentId) {
        List<Procurement> result;
        if (departmentId != null) {
            result = procurements.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        } else if (status != null) {
            result = procurements.findByStatusOrderByCreatedAtDesc(status);
        } else {
            result = procurements.findAllByOrderByCreatedAtDesc();
        }
        return result.stream().map(this::view).toList();
    }

    @Transactional
    public ProcurementDtos.ProcurementView createProcurement(ProcurementDtos.CreateProcurementRequest req,
                                                             String actor) {
        GovernmentDepartment dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        Budget budget = req.budgetId() == null ? null : budgets.findById(req.budgetId())
                .orElseThrow(() -> new NotFoundException("Budget not found"));
        if (budget != null && !budget.getDepartment().getId().equals(dept.getId())) {
            throw new IllegalArgumentException("Budget belongs to a different department");
        }
        Procurement p = new Procurement();
        p.setTitle(req.title());
        p.setDepartment(dept);
        p.setBudget(budget);
        p.setType(req.type());
        p.setStatus(DomainEnums.ProcurementStatus.PLANNED);
        p.setEstimatedAmount(Money.amount(req.estimatedAmount()));
        p.setStartDate(req.startDate());
        p.setEndDate(req.endDate());
        p.setDescription(req.description());
        procurements.save(p);
        audit.record(actor, "CREATE", "Procurement", p.getId(),
                "Created procurement " + p.getTitle() + " estimated " + p.getEstimatedAmount());
        return view(p);
    }

    @Transactional
    public ProcurementDtos.ProcurementView updateProcurementStatus(Long id, DomainEnums.ProcurementStatus status,
                                                                  String actor) {
        Procurement p = procurements.findById(id).orElseThrow(() -> new NotFoundException("Procurement not found"));
        p.setStatus(status);
        audit.record(actor, "UPDATE_STATUS", "Procurement", id, "Status set to " + status);
        return view(p);
    }

    // ---------- Tenders ----------

    @Transactional(readOnly = true)
    public List<ProcurementDtos.TenderView> listTenders() {
        return tenders.findAllByOrderByPublishDateDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ProcurementDtos.TenderView getTender(Long id) {
        return view(requireTender(id));
    }

    @Transactional
    public ProcurementDtos.TenderView createTender(ProcurementDtos.CreateTenderRequest req, String actor) {
        tenders.findByTenderNumber(req.tenderNumber()).ifPresent(t -> {
            throw new IllegalArgumentException("Tender number already exists");
        });
        GovernmentDepartment dept = departments.findById(req.departmentId())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        Procurement procurement = req.procurementId() == null ? null
                : procurements.findById(req.procurementId())
                    .orElseThrow(() -> new NotFoundException("Procurement not found"));
        Tender t = new Tender();
        t.setTenderNumber(req.tenderNumber());
        t.setTitle(req.title());
        t.setDescription(req.description());
        t.setDepartment(dept);
        t.setProcurement(procurement);
        t.setEstimatedValue(Money.amount(req.estimatedValue()));
        t.setPublishDate(req.publishDate());
        t.setClosingDate(req.closingDate());
        t.setStatus(DomainEnums.TenderStatus.PUBLISHED);
        tenders.save(t);
        if (procurement != null && procurement.getStatus() == DomainEnums.ProcurementStatus.PLANNED) {
            procurement.setStatus(DomainEnums.ProcurementStatus.TENDERING);
        }
        audit.record(actor, "CREATE", "Tender", t.getId(), "Published tender " + t.getTenderNumber());
        return view(t);
    }

    @Transactional
    public ProcurementDtos.BidView submitBid(Long tenderId, ProcurementDtos.CreateBidRequest req, String actor) {
        Tender t = requireTender(tenderId);
        if (t.getStatus() == DomainEnums.TenderStatus.AWARDED || t.getStatus() == DomainEnums.TenderStatus.CANCELLED) {
            throw new IllegalStateException("Tender is closed for bids");
        }
        Vendor v = vendors.findById(req.vendorId())
                .orElseThrow(() -> new NotFoundException("Vendor not found"));
        if (!v.isQualified()) {
            throw new IllegalStateException("Vendor must be qualified before submitting a bid");
        }
        Bid b = new Bid();
        b.setTender(t);
        b.setVendor(v);
        b.setAmount(Money.amount(req.amount()));
        b.setSubmittedAt(Instant.now());
        b.setStatus(DomainEnums.BidStatus.SUBMITTED);
        b.setComments(req.comments());
        bids.save(b);
        audit.record(actor, "SUBMIT_BID", "Tender", tenderId,
                "Bid " + b.getAmount() + " submitted by " + v.getName());
        return view(b);
    }

    @Transactional
    public ProcurementDtos.TenderView evaluateBid(Long tenderId, Long bidId, DomainEnums.BidStatus status,
                                                  BigDecimal technicalScore, BigDecimal financialScore,
                                                  String actor) {
        Tender t = requireTender(tenderId);
        Bid bid = bids.findById(bidId).orElseThrow(() -> new NotFoundException("Bid not found"));
        if (!bid.getTender().getId().equals(tenderId)) {
            throw new IllegalArgumentException("Bid does not belong to this tender");
        }
        bid.setStatus(status);
        if (technicalScore != null) {
            bid.setTechnicalScore(technicalScore);
        }
        if (financialScore != null) {
            bid.setFinancialScore(financialScore);
        }
        t.setStatus(DomainEnums.TenderStatus.EVALUATED);
        audit.record(actor, "EVALUATE_BID", "Tender", tenderId, "Bid " + bidId + " set to " + status);
        return view(t);
    }

    @Transactional
    public ProcurementDtos.TenderView awardTender(Long tenderId, Long bidId, String actor) {
        Tender t = requireTender(tenderId);
        Bid winner = bids.findById(bidId).orElseThrow(() -> new NotFoundException("Bid not found"));
        if (!winner.getTender().getId().equals(tenderId)) {
            throw new IllegalArgumentException("Bid does not belong to this tender");
        }
        if (t.getStatus() == DomainEnums.TenderStatus.AWARDED) {
            throw new IllegalStateException("Tender already awarded");
        }
        for (Bid b : bids.findByTenderIdOrderByAmountAsc(tenderId)) {
            if (b.getId().equals(bidId)) {
                b.setStatus(DomainEnums.BidStatus.AWARDED);
            } else if (b.getStatus() != DomainEnums.BidStatus.DISQUALIFIED) {
                b.setStatus(DomainEnums.BidStatus.REJECTED);
            }
        }
        t.setStatus(DomainEnums.TenderStatus.AWARDED);
        if (t.getProcurement() != null) {
            Procurement p = t.getProcurement();
            p.setVendor(winner.getVendor());
            p.setAwardedAmount(winner.getAmount());
            p.setStatus(DomainEnums.ProcurementStatus.AWARDED);
        }
        audit.record(actor, "AWARD", "Tender", tenderId,
                "Awarded to " + winner.getVendor().getName() + " for " + winner.getAmount());
        return view(t);
    }

    // ---------- Contracts ----------

    @Transactional(readOnly = true)
    public List<ProcurementDtos.ContractView> listContracts() {
        return contracts.findAllByOrderBySignedDateDesc().stream().map(this::view).toList();
    }

    @Transactional
    public ProcurementDtos.ContractView createContract(ProcurementDtos.CreateContractRequest req, String actor) {
        Vendor v = vendors.findById(req.vendorId())
                .orElseThrow(() -> new NotFoundException("Vendor not found"));
        Procurement p = req.procurementId() == null ? null : procurements.findById(req.procurementId())
                .orElseThrow(() -> new NotFoundException("Procurement not found"));
        Tender t = req.tenderId() == null ? null : tenders.findById(req.tenderId())
                .orElseThrow(() -> new NotFoundException("Tender not found"));
        if (p != null && p.getVendor() != null && !p.getVendor().getId().equals(v.getId())) {
            throw new IllegalArgumentException("Contract vendor does not match the awarded procurement vendor");
        }
        Contract c = new Contract();
        c.setContractNumber(req.contractNumber());
        c.setProcurement(p);
        c.setTender(t);
        c.setVendor(v);
        c.setValue(Money.amount(req.value()));
        c.setSignedDate(req.signedDate());
        c.setStartDate(req.startDate());
        c.setEndDate(req.endDate());
        c.setStatus(req.signedDate() == null ? DomainEnums.ContractStatus.DRAFT : DomainEnums.ContractStatus.ACTIVE);
        contracts.save(c);
        if (p != null && p.getStatus() != DomainEnums.ProcurementStatus.COMPLETED) {
            p.setStatus(DomainEnums.ProcurementStatus.CONTRACTED);
            if (p.getAwardedAmount() == null) {
                p.setAwardedAmount(c.getValue());
            }
        }
        audit.record(actor, "CREATE", "Contract", c.getId(),
                "Created contract " + c.getContractNumber() + " value " + c.getValue());
        return view(c);
    }

    @Transactional
    public ProcurementDtos.ContractView updateContractStatus(Long id, DomainEnums.ContractStatus status, String actor) {
        Contract c = contracts.findById(id).orElseThrow(() -> new NotFoundException("Contract not found"));
        c.setStatus(status);
        if (status == DomainEnums.ContractStatus.COMPLETED && c.getProcurement() != null) {
            c.getProcurement().setStatus(DomainEnums.ProcurementStatus.COMPLETED);
        }
        audit.record(actor, "UPDATE_STATUS", "Contract", id, "Contract status set to " + status);
        return view(c);
    }

    private Tender requireTender(Long id) {
        return tenders.findById(id).orElseThrow(() -> new NotFoundException("Tender not found"));
    }

    private ProcurementDtos.ProcurementView view(Procurement p) {
        List<Tender> tenderList = tenders.findByProcurementId(p.getId());
        long bidCount = tenderList.stream().mapToLong(t -> bids.countByTenderId(t.getId())).sum();
        return new ProcurementDtos.ProcurementView(p.getId(), p.getTitle(),
                p.getDepartment().getId(), p.getDepartment().getName(),
                p.getBudget() == null ? null : p.getBudget().getId(),
                p.getVendor() == null ? null : p.getVendor().getId(),
                p.getVendor() == null ? null : p.getVendor().getName(),
                p.getType().name(), p.getStatus().name(),
                Money.amount(p.getEstimatedAmount()),
                p.getAwardedAmount() == null ? null : Money.amount(p.getAwardedAmount()),
                p.getStartDate(), p.getEndDate(), p.getDescription(),
                tenderList.size(), bidCount, p.getCreatedAt());
    }

    private ProcurementDtos.TenderView view(Tender t) {
        List<ProcurementDtos.BidView> bidViews = bids.findByTenderIdOrderByAmountAsc(t.getId())
                .stream().map(this::view).toList();
        return new ProcurementDtos.TenderView(t.getId(), t.getTenderNumber(), t.getTitle(), t.getDescription(),
                t.getDepartment().getId(), t.getDepartment().getName(),
                t.getProcurement() == null ? null : t.getProcurement().getId(),
                Money.amount(t.getEstimatedValue()), t.getPublishDate(), t.getClosingDate(),
                t.getStatus().name(), bidViews.size(), bidViews);
    }

    private ProcurementDtos.BidView view(Bid b) {
        return new ProcurementDtos.BidView(b.getId(), b.getTender().getId(), b.getVendor().getId(),
                b.getVendor().getName(), Money.amount(b.getAmount()), b.getSubmittedAt(), b.getStatus().name(),
                b.getTechnicalScore(), b.getFinancialScore(), b.getComments());
    }

    private ProcurementDtos.ContractView view(Contract c) {
        return new ProcurementDtos.ContractView(c.getId(), c.getContractNumber(),
                c.getProcurement() == null ? null : c.getProcurement().getId(),
                c.getTender() == null ? null : c.getTender().getId(),
                c.getVendor().getId(), c.getVendor().getName(), Money.amount(c.getValue()),
                c.getSignedDate(), c.getStartDate(), c.getEndDate(), c.getStatus().name());
    }
}
