package gov.civicledger.service;

import gov.civicledger.domain.*;
import gov.civicledger.dto.AuditDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AuditService {

    private final AuditCaseRepository cases;
    private final AuditFindingRepository findings;
    private final GovernmentDepartmentRepository departments;
    private final AuditLogRepository auditLogs;
    private final AuditTrailService audit;

    public AuditService(AuditCaseRepository cases, AuditFindingRepository findings,
                        GovernmentDepartmentRepository departments, AuditLogRepository auditLogs,
                        AuditTrailService audit) {
        this.cases = cases;
        this.findings = findings;
        this.departments = departments;
        this.auditLogs = auditLogs;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AuditDtos.AuditCaseView> listCases() {
        return cases.findAllByOrderByOpenedDateDesc().stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public AuditDtos.AuditCaseDetail detail(Long id) {
        AuditCase c = require(id);
        List<AuditDtos.AuditFindingView> findingViews = findings
                .findByAuditCaseIdOrderByCreatedDateDesc(id).stream().map(this::view).toList();
        List<AuditDtos.AuditLogView> history = auditLogs
                .findByEntityTypeAndEntityIdOrderByCreatedAtDesc("AuditCase", id.toString())
                .stream().map(this::view).toList();
        return new AuditDtos.AuditCaseDetail(view(c), findingViews, history);
    }

    @Transactional
    public AuditDtos.AuditCaseView createCase(AuditDtos.CreateAuditCaseRequest req, String actor) {
        if (cases.existsByCaseNumber(req.caseNumber())) {
            throw new IllegalArgumentException("Audit case number already exists");
        }
        AuditCase c = new AuditCase();
        c.setCaseNumber(req.caseNumber());
        c.setTitle(req.title());
        if (req.departmentId() != null) {
            GovernmentDepartment dept = departments.findById(req.departmentId())
                    .orElseThrow(() -> new NotFoundException("Department not found"));
            c.setDepartment(dept);
        }
        c.setLeadAuditor(req.leadAuditor());
        c.setOpenedDate(req.openedDate() == null ? LocalDate.now() : req.openedDate());
        c.setSummary(req.summary());
        c.setStatus(DomainEnums.AuditCaseStatus.OPEN);
        cases.save(c);
        audit.record(actor, "CREATE", "AuditCase", c.getId(), "Opened audit case " + c.getCaseNumber());
        return view(c);
    }

    @Transactional
    public AuditDtos.AuditFindingView addFinding(Long caseId, AuditDtos.CreateFindingRequest req, String actor) {
        AuditCase c = require(caseId);
        AuditFinding f = new AuditFinding();
        f.setAuditCase(c);
        f.setFindingType(req.findingType());
        f.setSeverity(req.severity());
        f.setDescription(req.description());
        f.setRecommendation(req.recommendation());
        f.setAmountAtRisk(Money.amount(req.amountAtRisk()));
        f.setStatus(DomainEnums.FindingStatus.OPEN);
        f.setCreatedDate(LocalDate.now());
        findings.save(f);
        audit.record(actor, "CREATE", "AuditFinding", f.getId(),
                "Added " + f.getSeverity() + " finding to case " + c.getCaseNumber());
        return view(f);
    }

    @Transactional
    public AuditDtos.AuditFindingView updateFindingStatus(Long findingId, DomainEnums.FindingStatus status,
                                                          String actor) {
        AuditFinding f = findings.findById(findingId)
                .orElseThrow(() -> new NotFoundException("Finding not found"));
        f.setStatus(status);
        audit.record(actor, "UPDATE_STATUS", "AuditFinding", findingId, "Finding status set to " + status);
        return view(f);
    }

    @Transactional
    public AuditDtos.AuditCaseView closeCase(Long id, String actor) {
        AuditCase c = require(id);
        c.setStatus(DomainEnums.AuditCaseStatus.CLOSED);
        c.setClosedDate(LocalDate.now());
        audit.record(actor, "CLOSE", "AuditCase", id, "Closed audit case " + c.getCaseNumber());
        return view(c);
    }

    @Transactional(readOnly = true)
    public List<AuditDtos.AuditLogView> auditLog() {
        return auditLogs.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    private AuditCase require(Long id) {
        return cases.findById(id).orElseThrow(() -> new NotFoundException("Audit case not found"));
    }

    private AuditDtos.AuditCaseView view(AuditCase c) {
        long findingCount = findings.findByAuditCaseIdOrderByCreatedDateDesc(c.getId()).size();
        return new AuditDtos.AuditCaseView(c.getId(), c.getCaseNumber(), c.getTitle(),
                c.getDepartment() == null ? null : c.getDepartment().getId(),
                c.getDepartment() == null ? null : c.getDepartment().getName(),
                c.getStatus().name(), c.getOpenedDate(), c.getClosedDate(), c.getLeadAuditor(),
                c.getSummary(), findingCount, c.getCreatedAt());
    }

    private AuditDtos.AuditFindingView view(AuditFinding f) {
        return new AuditDtos.AuditFindingView(f.getId(), f.getAuditCase().getId(), f.getFindingType(),
                f.getSeverity().name(), f.getDescription(), f.getRecommendation(), f.getStatus().name(),
                f.getAmountAtRisk(), f.getCreatedDate());
    }

    private AuditDtos.AuditLogView view(AuditLog log) {
        return new AuditDtos.AuditLogView(log.getId(), log.getActor(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getDetails(), log.getIpAddress(), log.getCreatedAt());
    }
}
