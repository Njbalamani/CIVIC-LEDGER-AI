package gov.civicledger.repo;

import gov.civicledger.domain.PublicReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PublicReportRepository extends JpaRepository<PublicReport, Long> {
    List<PublicReport> findByPublicVisibleTrueOrderByPublishedAtDesc();
    List<PublicReport> findAllByOrderByCreatedAtDesc();
}
