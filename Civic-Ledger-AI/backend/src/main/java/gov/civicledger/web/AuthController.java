package gov.civicledger.web;

import gov.civicledger.dto.AuthDtos;
import gov.civicledger.security.CurrentUser;
import gov.civicledger.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/login")
    public AuthDtos.LoginResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthDtos.UserProfile me() {
        return authService.profile(currentUser.username());
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public List<AuthDtos.UserProfile> users() {
        return authService.listUsers();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('FINANCE_ADMIN')")
    public AuthDtos.UserProfile createUser(@Valid @RequestBody AuthDtos.CreateUserRequest request) {
        return authService.createUser(request);
    }
}
