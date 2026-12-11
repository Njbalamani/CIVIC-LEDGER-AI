package gov.civicledger.repo;

import gov.civicledger.domain.AuditFinding;
import gov.civicledger.domain.DomainEnums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface AuditFindingRepository extends JpaRepository<AuditFinding, Long> {
    List<AuditFinding> findByAuditCaseIdOrderByCreatedDateDesc(Long auditCaseId);
    long countByStatus(DomainEnums.FindingStatus status);
    long countBySeverity(DomainEnums.FindingSeverity severity);

    @Query("select coalesce(sum(f.amountAtRisk), 0) from AuditFinding f where f.status <> gov.civicledger.domain.DomainEnums.FindingStatus.RESOLVED")
    BigDecimal sumOpenAmountAtRisk();
}
