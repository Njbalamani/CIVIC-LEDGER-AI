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
@Table(name = "expenditure", indexes = {
        @Index(name = "idx_expenditure_department", columnList = "department_id"),
        @Index(name = "idx_expenditure_year", columnList = "fiscal_year_id"),
        @Index(name = "idx_expenditure_date", columnList = "expenditure_date"),
        @Index(name = "idx_expenditure_vendor", columnList = "vendor_id"),
        @Index(name = "idx_expenditure_category", columnList = "category")
})
@Getter
@Setter
@NoArgsConstructor
public class Expenditure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expenditure_department"))
    private GovernmentDepartment department;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fiscal_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expenditure_fiscal_year"))
    private FiscalYear fiscalYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_allocation_id", foreignKey = @ForeignKey(name = "fk_expenditure_allocation"))
    private BudgetAllocation budgetAllocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id", foreignKey = @ForeignKey(name = "fk_expenditure_vendor"))
    private Vendor vendor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", foreignKey = @ForeignKey(name = "fk_expenditure_project"))
    private PublicProject project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.SpendingCategory category = DomainEnums.SpendingCategory.OTHER;

    @NotNull
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "expenditure_date", nullable = false)
    private LocalDate expenditureDate;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "invoice_reference", length = 100)
    private String invoiceReference;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.ExpenditureStatus status = DomainEnums.ExpenditureStatus.PAID;

    @Column(name = "created_by", length = 120)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
