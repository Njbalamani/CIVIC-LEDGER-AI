package gov.civicledger.repo;

import gov.civicledger.domain.Budget;
import gov.civicledger.domain.DomainEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findByFiscalYearIdOrderByDepartmentNameAsc(Long fiscalYearId);

    Optional<Budget> findByFiscalYearIdAndDepartmentId(Long fiscalYearId, Long departmentId);

    long countByStatus(DomainEnums.BudgetStatus status);

    @Query("select coalesce(sum(b.totalAmount), 0) from Budget b " +
            "where b.fiscalYear.year = :year and b.status in :statuses")
    BigDecimal sumTotalForYear(@Param("year") Integer year,
                               @Param("statuses") Collection<DomainEnums.BudgetStatus> statuses);

    @Query("select coalesce(sum(b.totalAmount), 0) from Budget b " +
            "where b.fiscalYear.year = :year and b.department.id = :departmentId and b.status in :statuses")
    BigDecimal sumTotalForDepartmentYear(@Param("year") Integer year,
                                         @Param("departmentId") Long departmentId,
                                         @Param("statuses") Collection<DomainEnums.BudgetStatus> statuses);

    @Query("select b.department.id, b.department.name, coalesce(sum(b.totalAmount), 0) from Budget b " +
            "where b.fiscalYear.year = :year and b.status in :statuses " +
            "group by b.department.id, b.department.name order by b.department.name")
    List<Object[]> sumByDepartmentForYear(@Param("year") Integer year,
                                           @Param("statuses") Collection<DomainEnums.BudgetStatus> statuses);
}
