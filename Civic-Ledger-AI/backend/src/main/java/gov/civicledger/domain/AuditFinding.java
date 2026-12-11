package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "audit_finding", indexes = @Index(name = "idx_finding_case", columnList = "audit_case_id"))
@Getter
@Setter
@NoArgsConstructor
public class AuditFinding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audit_case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_finding_case"))
    private AuditCase auditCase;

    @Column(name = "finding_type", nullable = false, length = 100)
    private String findingType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.FindingSeverity severity = DomainEnums.FindingSeverity.LOW;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String recommendation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.FindingStatus status = DomainEnums.FindingStatus.OPEN;

    @Column(name = "amount_at_risk", precision = 19, scale = 4)
    private BigDecimal amountAtRisk;

    @Column(name = "created_date", nullable = false)
    private LocalDate createdDate = LocalDate.now();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
