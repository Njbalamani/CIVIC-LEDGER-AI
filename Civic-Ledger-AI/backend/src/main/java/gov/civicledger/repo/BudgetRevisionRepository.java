package gov.civicledger.repo;

import gov.civicledger.domain.BudgetRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BudgetRevisionRepository extends JpaRepository<BudgetRevision, Long> {
    List<BudgetRevision> findByBudgetIdOrderByRevisionNumberDesc(Long budgetId);
}
