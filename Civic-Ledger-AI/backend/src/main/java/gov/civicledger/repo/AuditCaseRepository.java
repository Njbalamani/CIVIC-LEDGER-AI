package gov.civicledger.repo;

import gov.civicledger.domain.AuditCase;
import gov.civicledger.domain.DomainEnums;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditCaseRepository extends JpaRepository<AuditCase, Long> {
    List<AuditCase> findAllByOrderByOpenedDateDesc();
    long countByStatus(DomainEnums.AuditCaseStatus status);
    boolean existsByCaseNumber(String caseNumber);
}
