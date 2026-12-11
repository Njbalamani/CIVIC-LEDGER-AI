package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProcurementDtos {

    private ProcurementDtos() {
    }

    public record ProcurementView(Long id, String title, Long departmentId, String departmentName,
                                  Long budgetId, Long vendorId, String vendorName, String type, String status,
                                  BigDecimal estimatedAmount, BigDecimal awardedAmount,
                                  LocalDate startDate, LocalDate endDate, String description,
                                  long tenderCount, long bidCount, Instant createdAt) {
    }

    public record CreateProcurementRequest(@NotBlank String title, @NotNull Long departmentId,
                                           Long budgetId, @NotNull DomainEnums.ProcurementType type,
                                           @NotNull @DecimalMin("0.01") BigDecimal estimatedAmount,
                                           LocalDate startDate, LocalDate endDate, String description) {
    }

    public record TenderView(Long id, String tenderNumber, String title, String description,
                             Long departmentId, String departmentName, Long procurementId,
                             BigDecimal estimatedValue, LocalDate publishDate, LocalDate closingDate,
                             String status, long bidCount, List<BidView> bids) {
    }

    public record CreateTenderRequest(@NotBlank String tenderNumber, @NotBlank String title,
                                      String description, @NotNull Long departmentId, Long procurementId,
                                      @NotNull @DecimalMin("0.01") BigDecimal estimatedValue,
                                      LocalDate publishDate, LocalDate closingDate) {
    }

    public record BidView(Long id, Long tenderId, Long vendorId, String vendorName,
                          BigDecimal amount, Instant submittedAt, String status,
                          BigDecimal technicalScore, BigDecimal financialScore, String comments) {
    }

    public record CreateBidRequest(@NotNull Long vendorId,
                                   @NotNull @DecimalMin("0.01") BigDecimal amount,
                                   String comments) {
    }

    public record ContractView(Long id, String contractNumber, Long procurementId, Long tenderId,
                               Long vendorId, String vendorName, BigDecimal value, LocalDate signedDate,
                               LocalDate startDate, LocalDate endDate, String status) {
    }

    public record CreateContractRequest(@NotBlank String contractNumber, Long procurementId,
                                        Long tenderId, @NotNull Long vendorId,
                                        @NotNull @DecimalMin("0.01") BigDecimal value,
                                        LocalDate signedDate, LocalDate startDate, LocalDate endDate) {
    }

    public record AwardRequest(@NotNull Long bidId) {
    }
}
