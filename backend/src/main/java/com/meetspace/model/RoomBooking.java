package com.meetspace.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "room_bookings")
public class RoomBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    @Column(nullable = false)
    private Long version;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private MeetingRoom room;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private AppUser owner;
    @Column(name = "idempotency_key", nullable = false, length = 100, updatable = false)
    private String idempotencyKey;
    @Column(name = "booker_name", nullable = false, length = 100)
    private String bookerName;
    @Column(name = "booker_email", nullable = false, length = 180)
    private String bookerEmail;
    @Column(nullable = false, length = 200)
    private String purpose;
    @Column(nullable = false)
    private int attendees;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private BookingStatus status;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected RoomBooking() {}

    public RoomBooking(MeetingRoom room, AppUser owner, String key, String purpose,
                       int attendees, Instant startsAt, Instant endsAt, Instant createdAt) {
        this.room = room;
        this.idempotencyKey = key;
        this.owner = Objects.requireNonNull(owner);
        this.bookerName = owner.getDisplayName();
        this.bookerEmail = owner.getEmail();
        this.purpose = purpose.trim();
        this.attendees = attendees;
        this.startsAt = BookingWindow.normalize(startsAt);
        this.endsAt = BookingWindow.normalize(endsAt);
        this.createdAt = BookingWindow.normalize(createdAt);
        this.status = BookingStatus.CONFIRMED;
    }

    public boolean matches(long roomId, String purpose, int attendees, Instant start, Instant end) {
        return room.getId() == roomId
                && this.purpose.equals(purpose.trim()) && this.attendees == attendees
                && startsAt.equals(BookingWindow.normalize(start)) && endsAt.equals(BookingWindow.normalize(end));
    }

    public void cancel(Instant now) {
        status = BookingStatus.CANCELLED;
        cancelledAt = BookingWindow.normalize(now);
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return owner == null ? null : owner.getId(); }
    public MeetingRoom getRoom() { return room; }
    public String getBookerName() { return bookerName; }
    public String getBookerEmail() { return bookerEmail; }
    public String getPurpose() { return purpose; }
    public int getAttendees() { return attendees; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public BookingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCancelledAt() { return cancelledAt; }
}
