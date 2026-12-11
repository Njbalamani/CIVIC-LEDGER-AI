package gov.civicledger.repo;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.domain.Procurement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface ProcurementRepository extends JpaRepository<Procurement, Long> {
    List<Procurement> findAllByOrderByCreatedAtDesc();
    List<Procurement> findByStatusOrderByCreatedAtDesc(DomainEnums.ProcurementStatus status);
    List<Procurement> findByDepartmentIdOrderByCreatedAtDesc(Long departmentId);
    long countByStatusIn(Collection<DomainEnums.ProcurementStatus> statuses);

    @Query("select coalesce(sum(p.awardedAmount), 0) from Procurement p where p.awardedAmount is not null")
    BigDecimal sumAwarded();

    @Query("select coalesce(sum(p.estimatedAmount), 0) from Procurement p")
    BigDecimal sumEstimated();
}
