package gov.civicledger.service;

import gov.civicledger.domain.AppUser;
import gov.civicledger.domain.GovernmentDepartment;
import gov.civicledger.dto.AuthDtos;
import gov.civicledger.repo.AppUserRepository;
import gov.civicledger.repo.GovernmentDepartmentRepository;
import gov.civicledger.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository users;
    private final GovernmentDepartmentRepository departments;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, AppUserRepository users,
                       GovernmentDepartmentRepository departments, PasswordEncoder encoder,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.departments = departments;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = users.findByUsername(request.username())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        String token = jwtService.generate(user.getUsername(), user.getRole().name());
        return new AuthDtos.LoginResponse(token, "Bearer", jwtService.getExpirationMs(), profile(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfile profile(String username) {
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return profile(user);
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.UserProfile> listUsers() {
        return users.findAll().stream().map(this::profile).toList();
    }

    @Transactional
    public AuthDtos.UserProfile createUser(AuthDtos.CreateUserRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (users.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }
        AppUser user = new AppUser();
        user.setUsername(request.username());
        user.setPasswordHash(encoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setRole(request.role());
        if (request.departmentId() != null) {
            GovernmentDepartment dept = departments.findById(request.departmentId())
                    .orElseThrow(() -> new IllegalArgumentException("Department not found"));
            user.setDepartment(dept);
        }
        return profile(users.save(user));
    }

    private AuthDtos.UserProfile profile(AppUser user) {
        return new AuthDtos.UserProfile(user.getId(), user.getUsername(), user.getFullName(),
                user.getEmail(), user.getRole().name(),
                user.getDepartment() == null ? null : user.getDepartment().getId(),
                user.getDepartment() == null ? null : user.getDepartment().getName());
    }
}
