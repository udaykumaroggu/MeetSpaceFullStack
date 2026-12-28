package com.meetspace.security;

import com.meetspace.model.AppUser;
import com.meetspace.exception.ApiException;
import com.meetspace.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserIdentity {
    private final UserRepository users;
    public UserIdentity(UserRepository users) { this.users = users; }

    public AppUser requireUser(Jwt token) {
        try {
            long id = Long.parseLong(token.getSubject());
            return users.findById(id).filter(AppUser::isEnabled)
                    .orElseThrow(UserIdentity::unauthorized);
        } catch (NumberFormatException | NullPointerException exception) {
            throw unauthorized();
        }
    }

    public Actor actor(Jwt token) {
        AppUser user = requireUser(token);
        return new Actor(user.getId(), user.getRole());
    }

    public static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required or the token is no longer valid.");
    }
}
