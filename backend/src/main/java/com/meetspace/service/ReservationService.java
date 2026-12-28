package com.meetspace.service;

import com.meetspace.dto.Requests.*;
import com.meetspace.dto.Responses.*;
import com.meetspace.exception.ApiException;
import com.meetspace.model.*;
import com.meetspace.repository.*;
import com.meetspace.security.Actor;
import com.meetspace.security.UserIdentity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ReservationService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final Clock clock;
    private final UserRepository users;

    public ReservationService(RoomRepository rooms, BookingRepository bookings, Clock clock, UserRepository users) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.clock = clock;
        this.users = users;
    }

    public PageResult<RoomView> listRooms(String search, Boolean active, int page, int size, String sort, String direction) {
        String term = search == null ? "" : search.trim();
        if (term.length() > 100) throw ApiException.badRequest("Search cannot exceed 100 characters.");
        Pageable pageable = Paging.sorted(page, size, sort, direction, Set.of("id", "code", "name", "capacity"));
        var result = active == null ? rooms.findByNameContainingIgnoreCase(term, pageable)
                                  : rooms.findByActiveAndNameContainingIgnoreCase(active, term, pageable);
        return PageResult.from(result.map(RoomView::from));
    }

    public RoomView getRoom(long id) { return RoomView.from(room(id)); }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RoomView createRoom(RoomRequest request) {
        checkCode(request.code(), null);
        return RoomView.from(rooms.saveAndFlush(new MeetingRoom(request.code(), request.name(),
                request.location(), request.capacity(), request.active())));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public RoomView updateRoom(long id, RoomRequest request) {
        MeetingRoom room = lockRoom(id);
        checkCode(request.code(), id);
        if (bookings.existsByRoom_IdAndStatusAndEndsAtAfterAndAttendeesGreaterThan(
                id, BookingStatus.CONFIRMED, clock.instant(), request.capacity())) {
            throw ApiException.conflict("CAPACITY_CONFLICT", "Capacity would be lower than an existing active reservation.");
        }
        room.update(request.code(), request.name(), request.location(), request.capacity(), request.active());
        return RoomView.from(rooms.saveAndFlush(room));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteRoom(long id) {
        MeetingRoom room = lockRoom(id);
        if (bookings.existsByRoom_Id(id)) {
            throw ApiException.conflict("ROOM_HAS_HISTORY", "Rooms with reservation history cannot be deleted. Deactivate the room instead.");
        }
        rooms.delete(room);
        rooms.flush();
    }

    public AvailabilityView availability(long id, Instant start, Instant end, int attendees) {
        start = BookingWindow.normalize(start);
        end = BookingWindow.normalize(end);
        validateWindow(start, end);
        if (attendees < 1 || attendees > 1000) throw ApiException.badRequest("Attendees must be between 1 and 1000.");
        MeetingRoom room = room(id);
        String reason = unavailableReason(room, start, end, attendees);
        return new AvailabilityView(id, start, end, attendees, reason == null, reason);
    }

    @Transactional
    public BookingResult createBooking(Actor actor, String key, BookingRequest request) {
        validateKey(key);
        // A retry should succeed even if the time window has since started or the room is inactive.
        var existing = bookings.findByOwner_IdAndIdempotencyKey(actor.id(), key);
        if (existing.isPresent()) return replay(existing.get(), request);

        // Acquire the room row lock BEFORE checking overlap or inserting the booking.
        MeetingRoom room = lockRoom(request.roomId());

        // Concurrent requests for the same room are serialized by the lock. Recheck key after acquiring it.
        existing = bookings.findByOwner_IdAndIdempotencyKey(actor.id(), key);
        if (existing.isPresent()) return replay(existing.get(), request);

        validateWindow(request.startsAt(), request.endsAt());
        String reason = unavailableReason(room, request.startsAt(), request.endsAt(), request.attendees());
        if (reason != null) {
            throw ApiException.conflict(reason, switch (reason) {
                case "ROOM_INACTIVE" -> "The room is inactive.";
                case "CAPACITY_EXCEEDED" -> "The room is too small for the requested attendees.";
                default -> "The room has a confirmed booking overlapping this time window.";
            });
        }

        AppUser owner = users.findById(actor.id()).filter(AppUser::isEnabled).orElseThrow(UserIdentity::unauthorized);
        RoomBooking booking = new RoomBooking(room, owner, key,
                request.purpose(), request.attendees(), request.startsAt(), request.endsAt(), clock.instant());
        return new BookingResult(BookingView.from(bookings.saveAndFlush(booking)), false);
    }

    public BookingView getBooking(Actor actor, long id) {
        RoomBooking booking = booking(id);
        assertAccess(actor, booking);
        return BookingView.from(booking);
    }

    public PageResult<BookingView> listBookings(Actor actor, Long roomId, BookingStatus status, Instant startsFrom, Instant startsBefore,
                                                int page, int size, String sort, String direction) {
        if (roomId != null) positiveId(roomId);
        if (startsFrom != null && startsBefore != null && !startsBefore.isAfter(startsFrom))
            throw ApiException.badRequest("startsBefore must be later than startsFrom.");
        Pageable pageable = Paging.sorted(page, size, sort, direction, Set.of("id", "startsAt", "createdAt", "status"));
        return PageResult.from(bookings.findAll(
                BookingSpecifications.matching(actor.isAdmin() ? null : actor.id(), roomId, status, startsFrom, startsBefore), pageable).map(BookingView::from));
    }

    @Transactional
    public BookingView changeStatus(Actor actor, long id, StatusRequest request) {
        positiveId(id);
        if (request.status() != BookingStatus.CANCELLED) {
            throw ApiException.badRequest("Only cancellation is supported. Create a new booking for a different time.");
        }

        // Obtain parent ID without loading a potentially stale booking into the persistence context.
        long roomId = bookings.findRoomId(id).orElseThrow(() -> ApiException.missing("Booking", id));
        lockRoom(roomId);
        RoomBooking booking = booking(id);
        assertAccess(actor, booking);
        if (booking.getStatus() == BookingStatus.CANCELLED) return BookingView.from(booking);
        Instant now = clock.instant();
        if (!BookingWindow.future(booking.getStartsAt(), now)) {
            throw ApiException.conflict("BOOKING_STARTED", "A booking cannot be cancelled after its scheduled start.");
        }
        booking.cancel(now);
        return BookingView.from(bookings.saveAndFlush(booking));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Summary summary() {
        return new Summary(rooms.count(), rooms.countByActiveTrue(), bookings.count(),
                bookings.countByStatus(BookingStatus.CONFIRMED), bookings.countByStatus(BookingStatus.CANCELLED));
    }

    private void assertAccess(Actor actor, RoomBooking booking) {
        if (!actor.canAccess(booking.getOwnerId()))
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this booking.");
    }

    private BookingResult replay(RoomBooking existing, BookingRequest request) {
        if (!existing.matches(request.roomId(), request.purpose(),
                request.attendees(), request.startsAt(), request.endsAt())) {
            throw ApiException.conflict("IDEMPOTENCY_CONFLICT", "The Idempotency-Key already belongs to a different booking request.");
        }
        return new BookingResult(BookingView.from(existing), true);
    }

    private String unavailableReason(MeetingRoom room, Instant startsAt, Instant endsAt, int attendees) {
        if (!room.isActive()) return "ROOM_INACTIVE";
        if (attendees > room.getCapacity()) return "CAPACITY_EXCEEDED";
        if (bookings.existsByRoom_IdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                room.getId(), BookingStatus.CONFIRMED, endsAt, startsAt)) return "BOOKING_OVERLAP";
        return null;
    }

    private void validateWindow(Instant start, Instant end) {
        if (!BookingWindow.validDuration(start, end))
            throw ApiException.badRequest("Booking duration must be between 15 minutes and 8 hours; end must follow start.");
        Instant now = clock.instant();
        if (!BookingWindow.future(start, now))
            throw ApiException.badRequest("Booking start time must be in the future.");
        // Bound timestamp input and planning horizon before persistence.
        if (start.isAfter(now.plus(java.time.Duration.ofDays(365))))
            throw ApiException.badRequest("Booking start must be within the next 365 days.");
    }

    private void validateKey(String key) {
        if (key == null || !key.matches("[A-Za-z0-9._:-]{8,100}"))
            throw ApiException.badRequest("Idempotency-Key must contain 8–100 letters, digits, periods, underscores, colons or hyphens.");
    }

    private void checkCode(String code, Long id) {
        rooms.findByCodeIgnoreCase(code.trim()).ifPresent(existing -> {
            if (!Objects.equals(id, existing.getId())) throw ApiException.conflict("DUPLICATE_ROOM_CODE", "Room code already exists.");
        });
    }

    private static void positiveId(long id) {
        if (id <= 0) throw ApiException.badRequest("ID must be a positive integer.");
    }

    private MeetingRoom room(long id) {
        positiveId(id);
        return rooms.findById(id).orElseThrow(() -> ApiException.missing("Room", id));
    }

    private MeetingRoom lockRoom(long id) {
        positiveId(id);
        return rooms.lockById(id).orElseThrow(() -> ApiException.missing("Room", id));
    }

    private RoomBooking booking(long id) {
        positiveId(id);
        return bookings.findById(id).orElseThrow(() -> ApiException.missing("Booking", id));
    }
}
