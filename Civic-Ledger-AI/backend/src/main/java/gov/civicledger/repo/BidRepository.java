package gov.civicledger.repo;

import gov.civicledger.domain.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {
    List<Bid> findByTenderIdOrderByAmountAsc(Long tenderId);
    long countByTenderId(Long tenderId);
}
