package com.meetspace.security;

import com.meetspace.model.UserRole;

public record Actor(long id, UserRole role) {
    public boolean isAdmin() { return role == UserRole.ADMIN; }

    public boolean canAccess(Long ownerId) {
        return isAdmin() || (ownerId != null && ownerId == id);
    }
}
