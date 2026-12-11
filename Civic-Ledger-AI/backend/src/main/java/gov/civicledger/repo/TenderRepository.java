package gov.civicledger.repo;

import gov.civicledger.domain.DomainEnums;
import gov.civicledger.domain.Tender;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenderRepository extends JpaRepository<Tender, Long> {
    Optional<Tender> findByTenderNumber(String tenderNumber);
    List<Tender> findAllByOrderByPublishDateDesc();
    List<Tender> findByStatusOrderByPublishDateDesc(DomainEnums.TenderStatus status);
    List<Tender> findByProcurementId(Long procurementId);
}
