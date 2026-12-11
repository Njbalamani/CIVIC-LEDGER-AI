package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class FinanceDtos {

    private FinanceDtos() {
    }

    public record VendorView(Long id, String name, String registrationNumber, String taxId,
                             String category, String contactEmail, String phone, String address,
                             boolean qualified, String qualificationNotes, String riskRating,
                             boolean active, Instant createdAt) {
    }

    public record CreateVendorRequest(@NotBlank String name, @NotBlank String registrationNumber,
                                      String taxId, @NotNull DomainEnums.VendorCategory category,
                                      @Email String contactEmail, String phone, String address,
                                      Boolean qualified, String qualificationNotes) {
    }

    public record UpdateVendorQualificationRequest(@NotNull Boolean qualified, String qualificationNotes,
                                                    String riskRating) {
    }

    public record ExpenditureView(Long id, Long departmentId, String departmentName,
                                  Long fiscalYearId, Integer fiscalYearYear,
                                  Long budgetAllocationId, String programName,
                                  Long vendorId, String vendorName, Long projectId, String projectName,
                                  String category, BigDecimal amount, LocalDate expenditureDate,
                                  String description, String invoiceReference, String paymentReference,
                                  String status, String createdBy) {
    }

    public record CreateExpenditureRequest(@NotNull Long departmentId, @NotNull Long fiscalYearId,
                                           Long budgetAllocationId, Long vendorId, Long projectId,
                                           @NotNull DomainEnums.SpendingCategory category,
                                           @NotNull @DecimalMin("0.01") BigDecimal amount,
                                           @NotNull LocalDate expenditureDate, String description,
                                           String invoiceReference, String paymentReference,
                                           DomainEnums.ExpenditureStatus status) {
    }

    public record PaymentView(Long id, Long vendorId, String vendorName, Long contractId,
                              String invoiceNumber, BigDecimal amount, String currency,
                              LocalDate paymentDate, String status, String reference, String description) {
    }

    public record CreatePaymentRequest(@NotNull Long vendorId, Long contractId, Long procurementId,
                                       String invoiceNumber,
                                       @NotNull @DecimalMin("0.01") BigDecimal amount,
                                       @NotBlank String currency, @NotNull LocalDate paymentDate,
                                       String reference, String description) {
    }
}
