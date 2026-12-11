package gov.civicledger.repo;

import gov.civicledger.domain.FiscalYear;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FiscalYearRepository extends JpaRepository<FiscalYear, Long> {
    Optional<FiscalYear> findByYear(Integer year);
    List<FiscalYear> findAllByOrderByYearDesc();
}
