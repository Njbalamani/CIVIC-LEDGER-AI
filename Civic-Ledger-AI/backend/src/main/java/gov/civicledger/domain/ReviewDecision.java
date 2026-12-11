package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "review_decision", indexes = @Index(name = "idx_decision_alert", columnList = "alert_id"))
@Getter
@Setter
@NoArgsConstructor
public class ReviewDecision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alert_id", nullable = false, foreignKey = @ForeignKey(name = "fk_decision_alert"))
    private AnomalyAlert alert;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DomainEnums.ReviewDecisionType decision;

    @Column(nullable = false, length = 120)
    private String reviewer;

    @Column(columnDefinition = "text")
    private String comments;

    @Column(name = "decided_at", nullable = false)
    private Instant decidedAt = Instant.now();
}
