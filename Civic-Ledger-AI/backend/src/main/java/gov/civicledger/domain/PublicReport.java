package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "public_report", indexes = @Index(name = "idx_report_public", columnList = "public_visible"))
@Getter
@Setter
@NoArgsConstructor
public class PublicReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 250)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false, length = 30)
    private DomainEnums.ReportType reportType;

    @Column(nullable = false, length = 60)
    private String period;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "published_by", length = 120)
    private String publishedBy;

    @Column(name = "document_ref", length = 300)
    private String documentRef;

    @Column(name = "public_visible", nullable = false)
    private boolean publicVisible = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_id", foreignKey = @ForeignKey(name = "fk_report_budget"))
    private Budget budget;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
