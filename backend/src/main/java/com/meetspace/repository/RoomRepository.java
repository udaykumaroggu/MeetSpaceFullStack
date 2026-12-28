package com.meetspace.repository;

import com.meetspace.model.MeetingRoom;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<MeetingRoom, Long> {
    Optional<MeetingRoom> findByCodeIgnoreCase(String code);
    Page<MeetingRoom> findByNameContainingIgnoreCase(String name, Pageable pageable);
    Page<MeetingRoom> findByActiveAndNameContainingIgnoreCase(boolean active, String name, Pageable pageable);
    long countByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from MeetingRoom r where r.id = :id")
    Optional<MeetingRoom> lockById(@Param("id") long id);
}
