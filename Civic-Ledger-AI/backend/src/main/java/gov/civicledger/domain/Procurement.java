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
@Table(name = "procurement", indexes = {
        @Index(name = "idx_procurement_department", columnList = "department_id"),
        @Index(name = "idx_procurement_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class Procurement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 250)
    private String title;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_procurement_department"))
    private GovernmentDepartment department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_id", foreignKey = @ForeignKey(name = "fk_procurement_budget"))
    private Budget budget;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id", foreignKey = @ForeignKey(name = "fk_procurement_vendor"))
    private Vendor vendor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.ProcurementType type = DomainEnums.ProcurementType.OPEN_TENDER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.ProcurementStatus status = DomainEnums.ProcurementStatus.PLANNED;

    @Column(name = "estimated_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedAmount = BigDecimal.ZERO;

    @Column(name = "awarded_amount", precision = 19, scale = 4)
    private BigDecimal awardedAmount;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
