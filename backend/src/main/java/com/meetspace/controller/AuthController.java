package com.meetspace.controller;

import com.meetspace.dto.AuthDtos.*;
import com.meetspace.security.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final UserIdentity identity;
    private final RequestLimiter limiter;

    public AuthController(AuthService auth, UserIdentity identity, RequestLimiter limiter) {
        this.auth = auth; this.identity = identity; this.limiter = limiter;
    }

    @PostMapping("/register")
    public ResponseEntity<UserView> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest servlet) {
        limiter.register(servlet.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(auth.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servlet) {
        limiter.login(servlet.getRemoteAddr(), request.email());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserView> me(@AuthenticationPrincipal Jwt token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(UserView.from(identity.requireUser(token)));
    }
}
