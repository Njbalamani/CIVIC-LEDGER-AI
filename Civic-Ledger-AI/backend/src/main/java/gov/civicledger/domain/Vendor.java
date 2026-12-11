package gov.civicledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "vendor", uniqueConstraints = @UniqueConstraint(name = "uk_vendor_registration", columnNames = "registration_number"))
@Getter
@Setter
@NoArgsConstructor
public class Vendor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "registration_number", nullable = false, length = 80)
    private String registrationNumber;

    @Column(name = "tax_id", length = 80)
    private String taxId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DomainEnums.VendorCategory category = DomainEnums.VendorCategory.OTHER;

    @Column(name = "contact_email", length = 200)
    private String contactEmail;

    @Column(length = 40)
    private String phone;

    @Column(columnDefinition = "text")
    private String address;

    @Column(nullable = false)
    private boolean qualified = false;

    @Column(name = "qualification_notes", columnDefinition = "text")
    private String qualificationNotes;

    @Column(name = "risk_rating", length = 20)
    private String riskRating = "UNASSESSED";

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
