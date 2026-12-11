package gov.civicledger.repo;

import gov.civicledger.domain.GovernmentDepartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GovernmentDepartmentRepository extends JpaRepository<GovernmentDepartment, Long> {
    Optional<GovernmentDepartment> findByCode(String code);
    List<GovernmentDepartment> findAllByOrderByNameAsc();
    List<GovernmentDepartment> findByActiveTrueOrderByNameAsc();
    boolean existsByCode(String code);
}
