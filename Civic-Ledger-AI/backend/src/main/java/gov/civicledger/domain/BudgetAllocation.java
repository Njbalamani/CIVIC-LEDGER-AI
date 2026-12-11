package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "budget_allocation", indexes = @Index(name = "idx_allocation_budget", columnList = "budget_id"))
@Getter
@Setter
@NoArgsConstructor
public class BudgetAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false, foreignKey = @ForeignKey(name = "fk_allocation_budget"))
    private Budget budget;

    @Column(name = "program_name", nullable = false, length = 200)
    private String programName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.SpendingCategory category = DomainEnums.SpendingCategory.OTHER;

    @NotNull
    @Column(name = "allocated_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal allocatedAmount = BigDecimal.ZERO;

    @Column(columnDefinition = "text")
    private String description;
}
