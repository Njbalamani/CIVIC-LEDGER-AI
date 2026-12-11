package gov.civicledger.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gov.civicledger.domain.*;
import gov.civicledger.dto.AlertDtos;
import gov.civicledger.exception.NotFoundException;
import gov.civicledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class AnomalyService {

    private final AnomalyAlertRepository alerts;
    private final ReviewDecisionRepository decisions;
    private final ExpenditureRepository expenditures;
    private final PaymentRepository payments;
    private final VendorRepository vendors;
    private final BudgetRepository budgets;
    private final FiscalYearRepository fiscalYears;
    private final AiClient ai;
    private final AuditTrailService audit;
    private final ObjectMapper mapper;

    public AnomalyService(AnomalyAlertRepository alerts, ReviewDecisionRepository decisions,
                          ExpenditureRepository expenditures, PaymentRepository payments,
                          VendorRepository vendors, BudgetRepository budgets,
                          FiscalYearRepository fiscalYears, AiClient ai,
                          AuditTrailService audit, ObjectMapper mapper) {
        this.alerts = alerts;
        this.decisions = decisions;
        this.expenditures = expenditures;
        this.payments = payments;
        this.vendors = vendors;
        this.budgets = budgets;
        this.fiscalYears = fiscalYears;
        this.ai = ai;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<AlertDtos.AlertView> list(DomainEnums.AlertStatus status) {
        List<AnomalyAlert> result = status == null
                ? alerts.findAllByOrderByDetectedAtDesc()
                : alerts.findByStatusOrderByDetectedAtDesc(status);
        return result.stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public AlertDtos.AlertDetail detail(Long id) {
        AnomalyAlert a = require(id);
        List<AlertDtos.DecisionView> ds = decisions.findByAlertIdOrderByDecidedAtDesc(id)
                .stream().map(this::view).toList();
        return new AlertDtos.AlertDetail(view(a), ds);
    }

    @Transactional
    public AlertDtos.AlertDetail review(Long id, AlertDtos.ReviewRequest req, String actor) {
        AnomalyAlert a = require(id);
        ReviewDecision d = new ReviewDecision();
        d.setAlert(a);
        d.setDecision(req.decision());
        d.setReviewer(actor);
        d.setComments(req.comments());
        d.setDecidedAt(Instant.now());
        decisions.save(d);

        a.setStatus(switch (req.decision()) {
            case DISMISS_FALSE_POSITIVE -> DomainEnums.AlertStatus.DISMISSED;
            case CONFIRM_CONCERN -> DomainEnums.AlertStatus.CONFIRMED;
            case RESOLVE -> DomainEnums.AlertStatus.RESOLVED;
            case INVESTIGATE, REQUEST_INFORMATION -> DomainEnums.AlertStatus.UNDER_REVIEW;
        });
        a.setReviewedBy(actor);
        a.setReviewedAt(Instant.now());
        audit.record(actor, "REVIEW_ALERT", "AnomalyAlert", id,
                "Decision " + req.decision() + " recorded");
        return detail(id);
    }

    @Transactional
    public AlertDtos.DetectionResult detect(Integer year, String actor) {
        FiscalYear fy = resolveYear(year);
        List<Expenditure> records = expenditures.findByFiscalYearIdOrderByExpenditureDateDesc(fy.getId());
        if (records.isEmpty()) {
            return new AlertDtos.DetectionResult(0, 0, "n/a", List.of(),
                    "No expenditure records found for fiscal year " + fy.getYear());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fiscal_year", fy.getYear());
        payload.put("records", records.stream().map(this::record).toList());
        payload.put("budget_context", budgetContext(fy.getYear()));

        JsonNode response = ai.detectAnomalies(payload);
        String modelVersion = response.path("model_version").asText("unknown");
        JsonNode items = response.path("alerts");

        int created = 0;
        int skipped = 0;
        Set<Long> vendorsWithDuplicate = new HashSet<>();

        for (JsonNode node : items) {
            Long expenditureId = node.hasNonNull("expenditure_id") ? node.get("expenditure_id").asLong() : null;
            DomainEnums.AlertType type = parseType(node.path("alert_type").asText());

            Expenditure expense = expenditureId == null ? null
                    : expenditures.findById(expenditureId).orElse(null);
            Long vendorId = node.hasNonNull("vendor_id") ? node.get("vendor_id").asLong()
                    : expense != null && expense.getVendor() != null ? expense.getVendor().getId() : null;

            if (expenditureId != null && alerts.existsByAlertTypeAndExpenditureId(type, expenditureId)) {
                skipped++;
                continue;
            }
            if (expenditureId == null && vendorId != null
                    && alerts.existsByAlertTypeAndVendorId(type, vendorId)) {
                skipped++;
                continue;
            }
            AnomalyAlert a = new AnomalyAlert();
            a.setAlertType(type);
            a.setSeverity(parseSeverity(node.path("severity").asText()));
            a.setScore(clampScore(node.path("score").asDouble(0.5)));
            a.setExplanation(node.path("explanation").asText(""));
            a.setModelVersion(modelVersion);
            a.setFactorsJson(node.path("factors").isMissingNode() ? "[]" : node.path("factors").toString());
            a.setStatus(DomainEnums.AlertStatus.OPEN);
            a.setDetectedAt(Instant.now());

            a.setExpenditure(expense);

            if (vendorId != null) {
                Vendor v = vendors.findById(vendorId).orElse(null);
                a.setVendor(v);
            }
            if (expense != null && expense.getProject() != null) {
                a.setProject(expense.getProject());
            }
            alerts.save(a);
            created++;
            if (type == DomainEnums.AlertType.DUPLICATE_PAYMENT && vendorId != null) {
                vendorsWithDuplicate.add(vendorId);
            }
        }

        // Backend corroboration: duplicate invoice numbers in recorded payments.
        for (Object[] row : payments.findDuplicateInvoiceGroups()) {
            Long vendorId = ((Number) row[0]).longValue();
            if (vendorsWithDuplicate.contains(vendorId)
                    || alerts.existsByAlertTypeAndVendorId(DomainEnums.AlertType.DUPLICATE_PAYMENT, vendorId)) {
                skipped++;
                continue;
            }
            Vendor v = vendors.findById(vendorId).orElse(null);
            long count = ((Number) row[2]).longValue();
            BigDecimal total = row[3] instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            AnomalyAlert a = new AnomalyAlert();
            a.setAlertType(DomainEnums.AlertType.DUPLICATE_PAYMENT);
            a.setSeverity(DomainEnums.AlertSeverity.HIGH);
            a.setStatus(DomainEnums.AlertStatus.OPEN);
            a.setScore(BigDecimal.valueOf(0.9));
            a.setVendor(v);
            a.setModelVersion("rule-duplicate-invoice-v1");
            a.setExplanation("The same invoice number appears on " + count
                    + " recorded payments to this vendor, totalling " + total
                    + ". This requires human verification before any conclusion.");
            a.setFactorsJson("[{\"factor\":\"Repeated invoice number\",\"value\":\"" + row[1]
                    + "\",\"detail\":\"" + count + " payments\"}]");
            a.setDetectedAt(Instant.now());
            alerts.save(a);
            created++;
        }

        audit.record(actor, "RUN_DETECTION", "AnomalyDetection", fy.getYear(),
                "Created " + created + " alerts, skipped " + skipped + ", model " + modelVersion);
        return new AlertDtos.DetectionResult(created, skipped, modelVersion, list(DomainEnums.AlertStatus.OPEN),
                "AI outputs are review signals, not proof of wrongdoing.");
    }

    @Transactional(readOnly = true)
    public List<AlertDtos.ModelInfo> models() {
        JsonNode node = ai.get("/models");
        List<AlertDtos.ModelInfo> result = new ArrayList<>();
        for (JsonNode m : node.path("models")) {
            result.add(new AlertDtos.ModelInfo(m.path("model_name").asText(), m.path("model_version").asText(),
                    m.path("status").asText(), m.path("description").asText(),
                    m.path("trained_at").asText(null), m.path("dataset_reference").asText(null)));
        }
        return result;
    }

    private FiscalYear resolveYear(Integer year) {
        if (year != null) {
            return fiscalYears.findByYear(year)
                    .orElseThrow(() -> new NotFoundException("Fiscal year not found"));
        }
        return fiscalYears.findAllByOrderByYearDesc().stream().findFirst()
                .orElseThrow(() -> new NotFoundException("No fiscal years configured"));
    }

    private Map<String, Object> record(Expenditure e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("department_id", e.getDepartment().getId());
        m.put("department_name", e.getDepartment().getName());
        m.put("vendor_id", e.getVendor() == null ? null : e.getVendor().getId());
        m.put("vendor_name", e.getVendor() == null ? null : e.getVendor().getName());
        m.put("category", e.getCategory().name());
        m.put("amount", e.getAmount());
        m.put("expenditure_date", e.getExpenditureDate().toString());
        m.put("invoice_reference", e.getInvoiceReference());
        m.put("status", e.getStatus().name());
        m.put("project_id", e.getProject() == null ? null : e.getProject().getId());
        return m;
    }

    private List<Map<String, Object>> budgetContext(Integer year) {
        List<Object[]> rows = budgets.sumByDepartmentForYear(year,
                List.of(DomainEnums.BudgetStatus.APPROVED, DomainEnums.BudgetStatus.REVISED,
                        DomainEnums.BudgetStatus.CLOSED));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("department_id", ((Number) row[0]).longValue());
            m.put("department_name", row[1]);
            m.put("budget", row[2]);
            result.add(m);
        }
        return result;
    }

    private DomainEnums.AlertType parseType(String raw) {
        try {
            return DomainEnums.AlertType.valueOf(raw);
        } catch (Exception e) {
            return DomainEnums.AlertType.UNUSUAL_SPENDING;
        }
    }

    private DomainEnums.AlertSeverity parseSeverity(String raw) {
        try {
            return DomainEnums.AlertSeverity.valueOf(raw);
        } catch (Exception e) {
            return DomainEnums.AlertSeverity.MEDIUM;
        }
    }

    private BigDecimal clampScore(double score) {
        double bounded = Math.max(0.0, Math.min(1.0, score));
        return BigDecimal.valueOf(bounded).setScale(4, RoundingMode.HALF_UP);
    }

    private AnomalyAlert require(Long id) {
        return alerts.findById(id).orElseThrow(() -> new NotFoundException("Alert not found"));
    }

    private AlertDtos.AlertView view(AnomalyAlert a) {
        return new AlertDtos.AlertView(a.getId(), a.getAlertType().name(), a.getSeverity().name(),
                a.getStatus().name(), a.getScore(),
                a.getExpenditure() == null ? null : a.getExpenditure().getId(),
                a.getVendor() == null ? null : a.getVendor().getId(),
                a.getVendor() == null ? null : a.getVendor().getName(),
                a.getProject() == null ? null : a.getProject().getId(),
                a.getProject() == null ? null : a.getProject().getName(),
                a.getModelVersion(), a.getExplanation(), a.getFactorsJson(),
                a.getDetectedAt(), a.getReviewedBy(), a.getReviewedAt());
    }

    private AlertDtos.DecisionView view(ReviewDecision d) {
        return new AlertDtos.DecisionView(d.getId(), d.getDecision().name(), d.getReviewer(),
                d.getComments(), d.getDecidedAt());
    }
}
