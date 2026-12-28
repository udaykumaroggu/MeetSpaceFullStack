package com.meetspace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meetspace.model.*;
import com.meetspace.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:meetspace-secure-test;DB_CLOSE_DELAY=-1",
    "app.seed-demo=false", "app.security.admin.email=", "app.security.admin.password=",
    "app.security.rate-limit.login-ip=1000", "app.security.rate-limit.register-ip=1000",
    "app.security.rate-limit.login-account=1000", "app.security.jwt.issuer=https://meetspace.local",
    "app.security.jwt.audience=meetspace-api", "app.security.jwt.require-configured-secret=false"
})
@AutoConfigureMockMvc
class MeetSpaceSecurityTest {
    // Test fixtures only; not runtime credentials.
    private static final String PASSWORD = "Example-Test-Only-972";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired RoomRepository rooms;
    @Autowired BookingRepository bookings;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired JwtDecoder jwtDecoder;

    @BeforeEach
    void reset() {
        bookings.deleteAllInBatch();
        rooms.deleteAllInBatch();
        users.deleteAllInBatch();
        users.saveAndFlush(new AppUser("Test Administrator", "admin@example.test", encoder.encode(PASSWORD), UserRole.ADMIN));
    }

    @Test
    void registrationHashesPasswordAndRejectsRoleInjection() throws Exception {
        register("alice@example.test").andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        AppUser user = users.findByEmailIgnoreCase("ALICE@example.test").orElseThrow();
        assertNotEquals(PASSWORD, user.getPasswordHash());
        assertTrue(encoder.matches(PASSWORD, user.getPasswordHash()));
        register("ALICE@example.test").andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("displayName", "Intruder", "email", "intruder@example.test",
                        "password", PASSWORD, "role", "ADMIN")))).andExpect(status().isBadRequest());
        assertTrue(users.findByEmailIgnoreCase("intruder@example.test").isEmpty());
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("displayName", "Short", "email", "short@example.test",
                        "password", "123")))).andExpect(status().isBadRequest());
    }

    @Test
    void unauthorizedInvalidAndExpiredTokensAreRejected() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/rooms")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get("/api/v1/rooms").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
        login("admin@example.test", "not-correct-password").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        login("missing@example.test", PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        String token = token("admin@example.test");
        Jwt valid = jwtDecoder.decode(token);
        assertEquals(List.of("ADMIN"), valid.getClaimAsStringList("roles"));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
        String[] parts = token.split("\\.");
        String changed = parts[0] + "." + parts[1] + "." + (parts[2].charAt(0) == 'A' ? "B" : "A") + parts[2].substring(1);
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(changed))).andExpect(status().isUnauthorized());
        Instant old = Instant.now().minusSeconds(600);
        JwtClaimsSet expired = JwtClaimsSet.builder().issuer("https://meetspace.local").audience(List.of("meetspace-api"))
                .subject(valid.getSubject()).issuedAt(old).notBefore(old).expiresAt(old.plusSeconds(60))
                .claim("roles", List.of("ADMIN")).build();
        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), expired)).getTokenValue();
        mvc.perform(get("/api/v1/rooms").header("Authorization", bearer(expiredToken))).andExpect(status().isUnauthorized());
    }

    @Test
    void roleAndObjectLevelAuthorization() throws Exception {
        register("alice@example.test").andExpect(status().isCreated());
        register("bob@example.test").andExpect(status().isCreated());
        String alice = token("alice@example.test"), bob = token("bob@example.test"), admin = token("admin@example.test");
        String room = json.writeValueAsString(Map.of("name", "Security Test Room", "code", "SEC-001",
                "capacity", 10, "location", "Floor 1", "active", true));
        mvc.perform(post("/api/v1/rooms").header("Authorization", bearer(alice))
                .contentType(MediaType.APPLICATION_JSON).content(room))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/summary").header("Authorization", bearer(alice))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/summary").header("Authorization", bearer(admin))).andExpect(status().isOk());
        long roomId = body(mvc.perform(post("/api/v1/rooms").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(room)).andExpect(status().isCreated())).get("id").asLong();
        mvc.perform(get("/api/v1/rooms").header("Authorization", bearer(alice))).andExpect(status().isOk());
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        String request = json.writeValueAsString(Map.of("roomId", roomId, "purpose", "Team planning", "attendees", 2,
                "startsAt", start.toString(), "endsAt", start.plusSeconds(3600).toString()));
        JsonNode booking = body(mvc.perform(post("/api/v1/bookings").header("Authorization", bearer(alice))
                .header("Idempotency-Key", "secure-test-001").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.bookerEmail").value("alice@example.test")));
        long id = booking.get("id").asLong();
        mvc.perform(post("/api/v1/bookings").header("Authorization", bearer(alice))
                .header("Idempotency-Key", "secure-test-001").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(header().string("Idempotency-Replayed", "true"));
        mvc.perform(get("/api/v1/bookings/" + id).header("Authorization", bearer(bob))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/bookings").header("Authorization", bearer(bob)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/bookings").header("Authorization", bearer(alice)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/bookings/" + id).header("Authorization", bearer(admin))).andExpect(status().isOk());
        String cancel = "{\"status\":\"CANCELLED\"}";
        mvc.perform(patch("/api/v1/bookings/" + id + "/status").header("Authorization", bearer(bob))
                .contentType(MediaType.APPLICATION_JSON).content(cancel)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/bookings/" + id + "/status").header("Authorization", bearer(alice))
                .contentType(MediaType.APPLICATION_JSON).content(cancel)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        // Same idempotency key is scoped per user, not globally.
        mvc.perform(post("/api/v1/bookings").header("Authorization", bearer(bob))
                .header("Idempotency-Key", "secure-test-001").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.bookerEmail").value("bob@example.test"));
    }

    private ResultActions register(String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("displayName", "Test User", "email", email, "password", PASSWORD))));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private String token(String email) throws Exception {
        return body(login(email, PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))).get("accessToken").asText();
    }

    private JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String bearer(String token) { return "Bearer " + token; }
}
