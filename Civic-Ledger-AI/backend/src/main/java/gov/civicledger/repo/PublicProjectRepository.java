package gov.civicledger.repo;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.domain.PublicProject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface PublicProjectRepository extends JpaRepository<PublicProject, Long> {
    List<PublicProject> findAllByOrderByPlannedEndAsc();
    List<PublicProject> findByPublicVisibleTrueOrderByPlannedEndAsc();
    List<PublicProject> findByStatusIn(Collection<DomainEnums.ProjectStatus> statuses);
    long countByStatus(DomainEnums.ProjectStatus status);

    @Query("select coalesce(sum(p.approvedBudget), 0) from PublicProject p")
    BigDecimal sumApprovedBudget();

    @Query("select coalesce(sum(p.currentExpenditure), 0) from PublicProject p")
    BigDecimal sumCurrentExpenditure();
}
