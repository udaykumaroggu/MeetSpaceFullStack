package com.meetspace.dto;

import com.meetspace.model.*;
import org.springframework.data.domain.Page;
import java.time.Instant;
import java.util.List;

public final class Responses {
    private Responses() {}

    public record RoomView(Long id, String code, String name, String location, int capacity, boolean active) {
        public static RoomView from(MeetingRoom room) {
            return new RoomView(room.getId(), room.getCode(), room.getName(), room.getLocation(), room.getCapacity(), room.isActive());
        }
    }

    public record BookingView(Long id, Long ownerId, Long roomId, String roomName, String bookerName, String bookerEmail,
                              String purpose, int attendees, Instant startsAt, Instant endsAt,
                              BookingStatus status, Instant createdAt, Instant cancelledAt) {
        public static BookingView from(RoomBooking b) {
            return new BookingView(b.getId(), b.getOwnerId(), b.getRoom().getId(), b.getRoom().getName(),
                    b.getBookerName(), b.getBookerEmail(), b.getPurpose(), b.getAttendees(),
                    b.getStartsAt(), b.getEndsAt(), b.getStatus(), b.getCreatedAt(), b.getCancelledAt());
        }
    }

    public record BookingResult(BookingView booking, boolean replayed) {}

    public record AvailabilityView(Long roomId, Instant startsAt, Instant endsAt, int attendees,
                                   boolean available, String reason) {}

    public record PageResult<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {
        public static <T> PageResult<T> from(Page<T> result) {
            return new PageResult<>(result.getContent(), result.getNumber(), result.getSize(),
                    result.getTotalElements(), result.getTotalPages(), result.isLast());
        }
    }

    public record Summary(long rooms, long activeRooms, long bookings, long confirmed, long cancelled) {}
}
