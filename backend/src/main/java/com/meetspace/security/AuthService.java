package com.meetspace.security;

import com.meetspace.dto.AuthDtos.*;
import com.meetspace.exception.ApiException;
import com.meetspace.model.AppUser;
import com.meetspace.model.UserRole;
import com.meetspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager manager;
    private final JwtEncoder tokens;
    private final Clock clock;
    private final String issuer, audience, adminEmail;
    private final long ttlSeconds;

    public AuthService(UserRepository users, PasswordEncoder encoder, AuthenticationManager manager,
                       JwtEncoder tokens, Clock clock,
                       @Value("${app.security.jwt.issuer}") String issuer,
                       @Value("${app.security.jwt.audience}") String audience,
                       @Value("${app.security.jwt.ttl-minutes}") long ttl,
                       @Value("${app.security.admin.email}") String adminEmail) {
        if (ttl < 5 || ttl > 60) throw new IllegalStateException("JWT_TTL_MINUTES must be between 5 and 60.");
        this.users = users; this.encoder = encoder; this.manager = manager; this.tokens = tokens;
        this.clock = clock; this.issuer = issuer; this.audience = audience;
        this.ttlSeconds = ttl * 60;
        this.adminEmail = normalize(adminEmail);
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        if (!PasswordPolicy.validNewPassword(request.password()))
            throw ApiException.badRequest("Password must have at least 12 characters and no more than 72 UTF-8 bytes.");
        String email = normalize(request.email());
        if (email.equals(adminEmail) || users.findByEmailIgnoreCase(email).isPresent())
            throw ApiException.conflict("EMAIL_UNAVAILABLE", "This email is unavailable.");
        return UserView.from(users.saveAndFlush(new AppUser(request.displayName(), email,
                encoder.encode(request.password()), UserRole.USER)));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        if (!PasswordPolicy.canHash(request.password())) throw invalidCredentials();
        String email = normalize(request.email());
        try {
            manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        } catch (AuthenticationException error) {
            throw invalidCredentials();
        }
        AppUser user = users.findByEmailIgnoreCase(email).filter(AppUser::isEnabled).orElseThrow(AuthService::invalidCredentials);
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(issuer).audience(List.of(audience)).subject(user.getId().toString())
            .issuedAt(now).notBefore(now).expiresAt(now.plusSeconds(ttlSeconds))
            .id(UUID.randomUUID().toString()).claim("roles", List.of(user.getRole().name())).build();
        String token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).type("JWT").build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", ttlSeconds, UserView.from(user));
    }

    static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password.");
    }
}
