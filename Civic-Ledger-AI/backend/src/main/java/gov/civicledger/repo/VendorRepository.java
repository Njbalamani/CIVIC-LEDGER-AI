package gov.civicledger.repo;

import gov.civicledger.domain.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VendorRepository extends JpaRepository<Vendor, Long> {
    Optional<Vendor> findByRegistrationNumber(String registrationNumber);
    List<Vendor> findAllByOrderByNameAsc();
    List<Vendor> findByNameContainingIgnoreCaseOrderByNameAsc(String name);
    long countByQualifiedTrue();
}
