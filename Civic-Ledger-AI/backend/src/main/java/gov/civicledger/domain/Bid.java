package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bid", indexes = @Index(name = "idx_bid_tender", columnList = "tender_id"))
@Getter
@Setter
@NoArgsConstructor
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tender_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_tender"))
    private Tender tender;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vendor_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bid_vendor"))
    private Vendor vendor;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.BidStatus status = DomainEnums.BidStatus.SUBMITTED;

    @Column(name = "technical_score", precision = 6, scale = 2)
    private BigDecimal technicalScore;

    @Column(name = "financial_score", precision = 6, scale = 2)
    private BigDecimal financialScore;

    @Column(columnDefinition = "text")
    private String comments;
}
