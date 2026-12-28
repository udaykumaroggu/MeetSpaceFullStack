package com.meetspace.model;

import jakarta.persistence.*;
import java.util.Locale;

@Entity
@Table(name = "meeting_rooms")
public class MeetingRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Version
    @Column(nullable = false)
    private Long version;
    @Column(nullable = false, length = 20)
    private String code;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, length = 120)
    private String location;
    @Column(nullable = false)
    private int capacity;
    @Column(nullable = false)
    private boolean active;

    protected MeetingRoom() {}

    public MeetingRoom(String code, String name, String location, int capacity, boolean active) {
        update(code, name, location, capacity, active);
    }

    public void update(String code, String name, String location, int capacity, boolean active) {
        this.code = code.trim().toUpperCase(Locale.ROOT);
        this.name = name.trim();
        this.location = location.trim();
        this.capacity = capacity;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public int getCapacity() { return capacity; }
    public boolean isActive() { return active; }
}
