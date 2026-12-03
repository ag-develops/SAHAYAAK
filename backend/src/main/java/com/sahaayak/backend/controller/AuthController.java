package com.sahaayak.backend.controller;

import com.sahaayak.backend.service.OtpDeliveryService;
import com.sahaayak.backend.service.OtpService;
import com.sahaayak.backend.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record PhoneRequest(@NotBlank @Pattern(regexp = "^\\+[1-9]\\d{7,14}$") String phone) {}
    public record VerifyRequest(@NotBlank @Pattern(regexp = "^\\+[1-9]\\d{7,14}$") String phone,
                                @NotBlank @Pattern(regexp = "^\\d{6}$") String otp) {}
    public record UserResponse(String phone, boolean authenticated) {}

    private final OtpService otpService;
    private final OtpDeliveryService delivery;
    private final SecurityContextRepository contextRepository;
    private final UserRepository users;

    public AuthController(OtpService otpService, OtpDeliveryService delivery,
                          SecurityContextRepository contextRepository, UserRepository users) {
        this.otpService = otpService;
        this.delivery = delivery;
        this.contextRepository = contextRepository;
        this.users = users;
    }

    @GetMapping("/csrf")
    public java.util.Map<String, String> csrf(CsrfToken token) {
        return java.util.Map.of("token", token.getToken());
    }

    @PostMapping("/otp/request")
    public ResponseEntity<?> requestOtp(@Valid @RequestBody PhoneRequest request) {
        String otp = otpService.issue(request.phone());
        delivery.send(request.phone(), otp);
        return ResponseEntity.accepted().body(java.util.Map.of("message", "If this number can receive messages, an OTP has been sent."));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody VerifyRequest request,
                                       HttpServletRequest servletRequest, HttpServletResponse response) {
        if (!otpService.verify(request.phone(), request.otp())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(java.util.Map.of("error", "Invalid or expired OTP."));
        }
        users.createIfMissing(request.phone());
        var authentication = new UsernamePasswordAuthenticationToken(
            request.phone(), null, AuthorityUtils.createAuthorityList("ROLE_USER"));
        new ChangeSessionIdAuthenticationStrategy().onAuthentication(authentication, servletRequest, response);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, servletRequest, response);
        return ResponseEntity.ok(new UserResponse(request.phone(), true));
    }

    @GetMapping("/me")
    public UserResponse me(org.springframework.security.core.Authentication authentication) {
        return new UserResponse(authentication.getName(), true);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return ResponseEntity.noContent().build();
    }
}
