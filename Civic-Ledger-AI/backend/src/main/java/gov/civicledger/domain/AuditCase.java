package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "audit_case", uniqueConstraints = @UniqueConstraint(name = "uk_audit_case_number", columnNames = "case_number"))
@Getter
@Setter
@NoArgsConstructor
public class AuditCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "case_number", nullable = false, length = 80)
    private String caseNumber;

    @Column(nullable = false, length = 250)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", foreignKey = @ForeignKey(name = "fk_audit_case_department"))
    private GovernmentDepartment department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private DomainEnums.AuditCaseStatus status = DomainEnums.AuditCaseStatus.OPEN;

    @Column(name = "opened_date", nullable = false)
    private LocalDate openedDate;

    @Column(name = "closed_date")
    private LocalDate closedDate;

    @Column(name = "lead_auditor", length = 150)
    private String leadAuditor;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
