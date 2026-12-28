package com.meetspace.dto;

import com.meetspace.model.BookingStatus;
import com.meetspace.model.BookingWindow;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class Requests {
    private Requests() {}

    public record RoomRequest(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{3,20}") String code,
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Size(max = 120) String location,
            @NotNull @Min(1) @Max(1000) Integer capacity,
            @NotNull Boolean active
    ) {
        public RoomRequest {
            if (code != null) code = code.trim();
            if (name != null) name = name.trim();
            if (location != null) location = location.trim();
        }
    }

    public record BookingRequest(
            @NotNull @Positive Long roomId,
            @NotBlank @Size(min = 3, max = 200) String purpose,
            @NotNull @Min(1) @Max(1000) Integer attendees,
            @NotNull Instant startsAt,
            @NotNull Instant endsAt
    ) {
        public BookingRequest {
            if (purpose != null) purpose = purpose.trim();
            startsAt = BookingWindow.normalize(startsAt);
            endsAt = BookingWindow.normalize(endsAt);
        }
    }

    public record StatusRequest(@NotNull BookingStatus status) {}
}
