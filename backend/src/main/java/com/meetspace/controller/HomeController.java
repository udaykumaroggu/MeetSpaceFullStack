package com.meetspace.controller;

import com.meetspace.dto.Responses.Summary;
import com.meetspace.service.ReservationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class HomeController {
    private final ReservationService service;
    public HomeController(ReservationService service) { this.service = service; }

    @GetMapping("/")
    public Map<String, Object> home() {
        return Map.of("application", "MeetSpace FullStack", "version", "v1", "status", "running",
                "endpoints", Map.of("rooms", "/api/v1/rooms", "bookings", "/api/v1/bookings",
                        "summary", "/api/v1/summary", "health", "/actuator/health",
                        "register", "/api/v1/auth/register", "login", "/api/v1/auth/login", "me", "/api/v1/auth/me"));
    }

    @GetMapping("/api/v1/summary")
    public Summary summary() { return service.summary(); }
}
