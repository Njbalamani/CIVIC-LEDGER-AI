package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AlertDtos {

    private AlertDtos() {
    }

    public record AlertView(Long id, String alertType, String severity, String status, BigDecimal score,
                            Long expenditureId, Long vendorId, String vendorName, Long projectId,
                            String projectName, String modelVersion, String explanation,
                            String factorsJson, Instant detectedAt, String reviewedBy, Instant reviewedAt) {
    }

    public record ReviewRequest(@NotNull DomainEnums.ReviewDecisionType decision, String comments) {
    }

    public record DecisionView(Long id, String decision, String reviewer, String comments, Instant decidedAt) {
    }

    public record AlertDetail(AlertView alert, List<DecisionView> decisions) {
    }

    public record DetectionResult(int created, int skipped, String modelVersion, List<AlertView> alerts,
                                  String note) {
    }

    public record ModelInfo(String modelName, String modelVersion, String status, String description,
                            String trainedAt, String datasetReference) {
    }
}
