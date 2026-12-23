package com.shopledger.api;

import com.shopledger.domain.ShopOwner;
import com.shopledger.repo.ShopOwnerRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class OwnerAuthController {
    private final ShopOwnerRepository owners;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    public OwnerAuthController(ShopOwnerRepository owners, AuthenticationManager authenticationManager, PasswordEncoder passwordEncoder) {
        this.owners = owners;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("ownerRegistered", owners.count() > 0);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public OwnerView register(@Valid @RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        if (owners.count() > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An owner account is already registered. Please sign in.");
        }
        String email = normalizeEmail(request.email());
        if (owners.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already registered.");
        }
        ShopOwner owner = owners.save(new ShopOwner(request.name().trim(), email, passwordEncoder.encode(request.password())));
        signIn(authenticate(email, request.password()), httpRequest);
        return new OwnerView(owner.getName(), owner.getEmail());
    }

    @PostMapping("/login")
    public OwnerView login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String email = normalizeEmail(request.email());
        ShopOwner owner = owners.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        signIn(authenticate(email, request.password()), httpRequest);
        return new OwnerView(owner.getName(), owner.getEmail());
    }

    @GetMapping("/me")
    public OwnerView me(Authentication authentication) {
        ShopOwner owner = owners.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        return new OwnerView(owner.getName(), owner.getEmail());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Map.of("message", "Signed out.");
    }

    private Authentication authenticate(String email, String password) {
        try {
            return authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        } catch (AuthenticationException error) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
    }

    private void signIn(Authentication authentication, HttpServletRequest request) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        HttpSession session = request.getSession(false);
        if (session != null) request.changeSessionId();
        request.getSession(true).setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public record RegisterRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 100) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) String password
    ) {}

    public record OwnerView(String name, String email) {}
}
