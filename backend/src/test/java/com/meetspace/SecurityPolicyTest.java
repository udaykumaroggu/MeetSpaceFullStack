package com.meetspace;

import com.meetspace.model.UserRole;
import com.meetspace.security.Actor;
import com.meetspace.security.PasswordPolicy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SecurityPolicyTest {
    @Test void passwordLengthAndUtf8Boundary() {
        assertFalse(PasswordPolicy.validNewPassword("short"));
        assertTrue(PasswordPolicy.validNewPassword("long enough password"));
        assertTrue(PasswordPolicy.validNewPassword("a".repeat(72)));
        assertFalse(PasswordPolicy.validNewPassword("a".repeat(73)));
        assertTrue(PasswordPolicy.validNewPassword("€".repeat(24)));
        assertFalse(PasswordPolicy.validNewPassword("€".repeat(25)));
    }
    @Test void bookingOwnership() {
        Actor user = new Actor(1, UserRole.USER);
        Actor admin = new Actor(2, UserRole.ADMIN);
        assertTrue(user.canAccess(1L));
        assertFalse(user.canAccess(2L));
        assertFalse(user.canAccess(null));
        assertTrue(admin.canAccess(1L));
        assertTrue(admin.canAccess(null));
    }
}
