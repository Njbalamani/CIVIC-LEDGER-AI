package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "tender", uniqueConstraints = @UniqueConstraint(name = "uk_tender_number", columnNames = "tender_number"))
@Getter
@Setter
@NoArgsConstructor
public class Tender {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "tender_number", nullable = false, length = 80)
    private String tenderNumber;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tender_department"))
    private GovernmentDepartment department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "procurement_id", foreignKey = @ForeignKey(name = "fk_tender_procurement"))
    private Procurement procurement;

    @Column(name = "estimated_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedValue = BigDecimal.ZERO;

    @Column(name = "publish_date")
    private LocalDate publishDate;

    @Column(name = "closing_date")
    private LocalDate closingDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.TenderStatus status = DomainEnums.TenderStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
