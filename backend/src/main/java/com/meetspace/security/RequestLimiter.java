package com.meetspace.security;

import com.meetspace.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

@Component
public class RequestLimiter {
    private record Window(long expires, int count) {}
    private final Map<String, Window> windows = new HashMap<>();
    private final Clock clock;
    private final int loginIp, loginAccount, registerIp;

    public RequestLimiter(Clock clock,
                          @Value("${app.security.rate-limit.login-ip}") int loginIp,
                          @Value("${app.security.rate-limit.login-account}") int loginAccount,
                          @Value("${app.security.rate-limit.register-ip}") int registerIp) {
        this.clock = clock; this.loginIp = loginIp; this.loginAccount = loginAccount; this.registerIp = registerIp;
    }

    public synchronized void login(String ip, String email) {
        check("login:ip:" + ip, loginIp);
        check("login:account:" + AuthService.normalize(email), loginAccount);
    }

    public synchronized void register(String ip) { check("register:ip:" + ip, registerIp); }

    private void check(String key, int limit) {
        long now = clock.instant().getEpochSecond();
        windows.entrySet().removeIf(entry -> entry.getValue().expires() <= now);
        Window previous = windows.get(key);
        if (previous != null && previous.count() >= limit || previous == null && windows.size() >= 10000)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many attempts. Try again in 60 seconds.");
        windows.put(key, previous == null ? new Window(now + 60, 1) : new Window(previous.expires(), previous.count() + 1));
    }
}
