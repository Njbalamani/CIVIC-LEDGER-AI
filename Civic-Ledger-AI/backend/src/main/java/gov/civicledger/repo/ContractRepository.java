package gov.civicledger.repo;

import gov.civicledger.domain.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface ContractRepository extends JpaRepository<Contract, Long> {
    List<Contract> findAllByOrderBySignedDateDesc();
    long countByVendorId(Long vendorId);

    @Query("select coalesce(sum(c.value), 0) from Contract c where c.status <> gov.civicledger.domain.DomainEnums.ContractStatus.TERMINATED")
    BigDecimal sumActiveContractValue();
}
