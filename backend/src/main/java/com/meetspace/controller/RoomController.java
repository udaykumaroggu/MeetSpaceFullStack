package com.meetspace.controller;

import com.meetspace.dto.Requests.RoomRequest;
import com.meetspace.dto.Responses.*;
import com.meetspace.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {
    private final ReservationService service;
    public RoomController(ReservationService service) { this.service = service; }

    @GetMapping
    public PageResult<RoomView> list(
            @RequestParam(name = "search", defaultValue = "") String search,
            @RequestParam(name = "active", required = false) Boolean active,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "direction", defaultValue = "asc") String direction) {
        return service.listRooms(search, active, page, size, sort, direction);
    }

    @GetMapping("/{id}")
    public RoomView get(@PathVariable("id") long id) { return service.getRoom(id); }

    @PostMapping
    public ResponseEntity<RoomView> create(@Valid @RequestBody RoomRequest request) {
        RoomView result = service.createRoom(request);
        return ResponseEntity.created(URI.create("/api/v1/rooms/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    public RoomView update(@PathVariable("id") long id, @Valid @RequestBody RoomRequest request) {
        return service.updateRoom(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        service.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/availability")
    public AvailabilityView availability(@PathVariable("id") long id,
            @RequestParam("startsAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startsAt,
            @RequestParam("endsAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endsAt,
            @RequestParam(name = "attendees", defaultValue = "1") int attendees) {
        return service.availability(id, startsAt, endsAt, attendees);
    }
}
