package com.meetspace.config;

import com.meetspace.dto.AuthDtos.RegisterRequest;
import com.meetspace.model.*;
import com.meetspace.repository.UserRepository;
import com.meetspace.security.PasswordPolicy;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(0)
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(AdminBootstrap.class);
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final String email, password;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder, Validator validator,
                          @Value("${app.security.admin.email}") String email,
                          @Value("${app.security.admin.password}") String password) {
        this.users = users; this.encoder = encoder; this.validator = validator;
        this.email = email; this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            LOG.info("Administrator bootstrap skipped; set APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD on first run.");
            return;
        }
        if (email.isBlank() || password.isBlank() || !PasswordPolicy.validNewPassword(password)
                || !validator.validate(new RegisterRequest("Administrator", email, password)).isEmpty())
            throw new IllegalStateException("Set a valid admin email and password (12+ characters, up to 72 UTF-8 bytes).");
        var existing = users.findByEmailIgnoreCase(email.trim());
        if (existing.isPresent()) {
            if (existing.get().getRole() != UserRole.ADMIN)
                throw new IllegalStateException("Configured admin email is already a regular user. Choose another email.");
            LOG.info("Administrator already exists; password was not changed.");
            return;
        }
        users.saveAndFlush(new AppUser("Administrator", email, encoder.encode(password), UserRole.ADMIN));
        LOG.info("Administrator account created.");
    }
}
