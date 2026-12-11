package gov.civicledger.repo;

import gov.civicledger.domain.BudgetAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface BudgetAllocationRepository extends JpaRepository<BudgetAllocation, Long> {
    List<BudgetAllocation> findByBudgetIdOrderByProgramNameAsc(Long budgetId);

    @Query("select coalesce(sum(a.allocatedAmount), 0) from BudgetAllocation a where a.budget.id = :budgetId")
    BigDecimal sumAllocatedForBudget(@Param("budgetId") Long budgetId);
}
