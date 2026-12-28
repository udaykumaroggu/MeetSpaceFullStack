package com.meetspace.repository;

import com.meetspace.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<RoomBooking, Long>, JpaSpecificationExecutor<RoomBooking> {
    @Override
    @EntityGraph(attributePaths = "room")
    Optional<RoomBooking> findById(Long id);

    @EntityGraph(attributePaths = "room")
    Optional<RoomBooking> findByOwner_IdAndIdempotencyKey(long ownerId, String key);

    // For existing [start,end), overlaps if existing.start < requested.end and existing.end > requested.start.
    boolean existsByRoom_IdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
            long roomId, BookingStatus status, Instant requestedEnd, Instant requestedStart);

    boolean existsByRoom_IdAndStatusAndEndsAtAfterAndAttendeesGreaterThan(
            long roomId, BookingStatus status, Instant now, int capacity);

    boolean existsByRoom_Id(long roomId);
    long countByStatus(BookingStatus status);

    @Query("select b.room.id from RoomBooking b where b.id = :id")
    Optional<Long> findRoomId(@Param("id") long id);

    @Override
    @EntityGraph(attributePaths = "room")
    Page<RoomBooking> findAll(Specification<RoomBooking> specification, Pageable pageable);
}
