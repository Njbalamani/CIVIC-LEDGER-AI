package gov.civicledger.repo;

import gov.civicledger.domain.AnomalyAlert;
import gov.civicledger.domain.DomainEnums;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnomalyAlertRepository extends JpaRepository<AnomalyAlert, Long> {
    List<AnomalyAlert> findAllByOrderByDetectedAtDesc();
    List<AnomalyAlert> findByStatusOrderByDetectedAtDesc(DomainEnums.AlertStatus status);
    long countByStatus(DomainEnums.AlertStatus status);
    long countBySeverity(DomainEnums.AlertSeverity severity);
    boolean existsByAlertTypeAndExpenditureId(DomainEnums.AlertType type, Long expenditureId);
    boolean existsByAlertTypeAndVendorId(DomainEnums.AlertType type, Long vendorId);
    List<AnomalyAlert> findByExpenditureId(Long expenditureId);
}
