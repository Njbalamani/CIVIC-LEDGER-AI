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
@Table(name = "public_project", uniqueConstraints = @UniqueConstraint(name = "uk_project_code", columnNames = "code"))
@Getter
@Setter
@NoArgsConstructor
public class PublicProject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 250)
    private String name;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_project_department"))
    private GovernmentDepartment department;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DomainEnums.ProjectStatus status = DomainEnums.ProjectStatus.PLANNED;

    @Column(name = "planned_start")
    private LocalDate plannedStart;

    @Column(name = "planned_end")
    private LocalDate plannedEnd;

    @Column(name = "actual_start")
    private LocalDate actualStart;

    @Column(name = "actual_end")
    private LocalDate actualEnd;

    @Column(name = "approved_budget", nullable = false, precision = 19, scale = 4)
    private BigDecimal approvedBudget = BigDecimal.ZERO;

    @Column(name = "current_expenditure", nullable = false, precision = 19, scale = 4)
    private BigDecimal currentExpenditure = BigDecimal.ZERO;

    @Column(length = 200)
    private String location;

    @Column(name = "progress_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal progressPercent = BigDecimal.ZERO;

    @Column(name = "public_visible", nullable = false)
    private boolean publicVisible = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
