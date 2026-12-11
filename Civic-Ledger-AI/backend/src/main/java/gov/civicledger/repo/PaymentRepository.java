package gov.civicledger.repo;

import gov.civicledger.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findTop300ByOrderByPaymentDateDesc();
    List<Payment> findByVendorIdOrderByPaymentDateDesc(Long vendorId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = gov.civicledger.domain.DomainEnums.PaymentStatus.PAID")
    BigDecimal sumPaid();

    @Query(value = "select p.vendor_id, p.invoice_number, count(*), coalesce(sum(p.amount),0) " +
            "from payment p where p.invoice_number is not null " +
            "group by p.vendor_id, p.invoice_number having count(*) > 1", nativeQuery = true)
    List<Object[]> findDuplicateInvoiceGroups();
}
