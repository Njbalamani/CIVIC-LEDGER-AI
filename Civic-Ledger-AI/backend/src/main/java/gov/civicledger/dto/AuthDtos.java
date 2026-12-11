package gov.civicledger.dto;

import gov.civicledger.domain.DomainEnums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, String tokenType, long expiresInMs, UserProfile user) {
    }

    public record UserProfile(Long id, String username, String fullName, String email,
                              String role, Long departmentId, String departmentName) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 80) String username,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotNull DomainEnums.Role role,
            Long departmentId) {
    }
}
