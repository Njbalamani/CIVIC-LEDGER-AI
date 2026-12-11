package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "anomaly_alert", indexes = {
        @Index(name = "idx_alert_status", columnList = "status"),
        @Index(name = "idx_alert_severity", columnList = "severity"),
        @Index(name = "idx_alert_detected", columnList = "detected_at")
})
@Getter
@Setter
@NoArgsConstructor
public class AnomalyAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 30)
    private DomainEnums.AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.AlertSeverity severity = DomainEnums.AlertSeverity.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.AlertStatus status = DomainEnums.AlertStatus.OPEN;

    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal score;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expenditure_id", foreignKey = @ForeignKey(name = "fk_alert_expenditure"))
    private Expenditure expenditure;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id", foreignKey = @ForeignKey(name = "fk_alert_vendor"))
    private Vendor vendor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", foreignKey = @ForeignKey(name = "fk_alert_project"))
    private PublicProject project;

    @Column(name = "model_version", length = 60)
    private String modelVersion;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(name = "factors_json", columnDefinition = "text")
    private String factorsJson;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt = Instant.now();

    @Column(name = "reviewed_by", length = 120)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    public boolean isOpen() {
        return status == DomainEnums.AlertStatus.OPEN;
    }
}
