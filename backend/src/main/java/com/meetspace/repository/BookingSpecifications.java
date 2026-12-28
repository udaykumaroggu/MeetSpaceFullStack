package com.meetspace.repository;

import com.meetspace.model.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class BookingSpecifications {
    private BookingSpecifications() {}

    public static Specification<RoomBooking> matching(Long ownerId, Long roomId, BookingStatus status, Instant startsFrom, Instant startsBefore) {
        return (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            if (ownerId != null) filters.add(cb.equal(root.get("owner").get("id"), ownerId));
            if (roomId != null) filters.add(cb.equal(root.get("room").get("id"), roomId));
            if (status != null) filters.add(cb.equal(root.get("status"), status));
            if (startsFrom != null) filters.add(cb.greaterThanOrEqualTo(root.<Instant>get("startsAt"), startsFrom));
            if (startsBefore != null) filters.add(cb.lessThan(root.<Instant>get("startsAt"), startsBefore));
            return cb.and(filters.toArray(Predicate[]::new));
        };
    }
}
