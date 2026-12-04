package com.shreya.hospital.controller;

import com.shreya.hospital.dto.AdminUserDto;
import com.shreya.hospital.dto.ChangePasswordRequest;
import com.shreya.hospital.dto.LoginRequest;
import com.shreya.hospital.entity.AdminUser;
import com.shreya.hospital.exception.BadRequestException;
import com.shreya.hospital.exception.RateLimitException;
import com.shreya.hospital.repository.AdminUserRepository;
import com.shreya.hospital.security.AdminUserPrincipal;
import com.shreya.hospital.security.RateLimitService;
import com.shreya.hospital.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/api")
public class AdminAuthController {

    private final AuthenticationManager authenticationManager;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final RateLimitService rateLimitService;
    private final AuditLogService auditLogService;
    private final HttpSessionSecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AdminAuthController(AuthenticationManager authenticationManager,
                               AdminUserRepository adminUserRepository,
                               PasswordEncoder passwordEncoder,
                               RateLimitService rateLimitService,
                               AuditLogService auditLogService) {
        this.authenticationManager = authenticationManager;
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.rateLimitService = rateLimitService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest req,
                                                     HttpServletRequest request,
                                                     HttpServletResponse response) {
        String ip = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        if (rateLimitService.isLoginBlocked(ip)) {
            throw new RateLimitException("Too many failed login attempts. Please wait 5 minutes before trying again.");
        }

        try {
            Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername().trim(), req.getPassword())
            );
            rateLimitService.resetLoginFailures(ip);

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            request.getSession(true);
            securityContextRepository.saveContext(context, request, response);

            AdminUserPrincipal principal = (AdminUserPrincipal) auth.getPrincipal();
            AdminUser user = principal.getAdminUser();
            user.setLastLoginAt(LocalDateTime.now());
            adminUserRepository.save(user);

            auditLogService.log(user.getUsername(), "LOGIN", "AdminUser", String.valueOf(user.getId()),
                    "Successful admin login", ip);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("success", true);
            body.put("message", "Login successful.");
            body.put("user", toUserDto(user));
            return ResponseEntity.ok(body);
        } catch (BadCredentialsException ex) {
            rateLimitService.recordLoginFailure(ip);
            auditLogService.log(req.getUsername().trim(), "LOGIN_FAILED", "AdminUser", null,
                    "Failed login attempt", ip);
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("error", "Invalid username or password.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest request, Authentication auth) {
        String username = auth != null ? auth.getName() : "unknown";
        String ip = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        auditLogService.log(username, "LOGOUT", "AdminUser", null, "Admin logged out", ip);
        return Map.of("success", true, "message", "Logged out successfully.");
    }

    @GetMapping({"/me", "/check"})
    public Map<String, Object> me(Authentication auth) {
        AdminUserPrincipal principal = (AdminUserPrincipal) auth.getPrincipal();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("valid", true);
        body.put("user", toUserDto(principal.getAdminUser()));
        return body;
    }

    @PostMapping("/change-password")
    public Map<String, Object> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                              Authentication auth,
                                              HttpServletRequest request) {
        AdminUserPrincipal principal = (AdminUserPrincipal) auth.getPrincipal();
        AdminUser user = adminUserRepository.findById(principal.getAdminUser().getId())
                .orElseThrow(() -> new BadRequestException("User not found."));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (req.getCurrentPassword().equals(req.getNewPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        adminUserRepository.save(user);
        auditLogService.log(user.getUsername(), "PASSWORD_CHANGED", "AdminUser", String.valueOf(user.getId()),
                "Admin changed password", request.getRemoteAddr());
        return Map.of("success", true, "message", "Password updated successfully.");
    }

    private AdminUserDto toUserDto(AdminUser u) {
        AdminUserDto dto = new AdminUserDto();
        dto.setId(u.getId());
        dto.setUsername(u.getUsername());
        dto.setEmail(u.getEmail());
        dto.setFullName(u.getFullName());
        dto.setRole(u.getRole());
        dto.setActive(u.isActive());
        dto.setLastLoginAt(u.getLastLoginAt());
        dto.setCreatedAt(u.getCreatedAt());
        return dto;
    }
}
