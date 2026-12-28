package com.meetspace.config;

import com.meetspace.model.MeetingRoom;
import com.meetspace.repository.RoomRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true", matchIfMissing = true)
public class DemoData implements ApplicationRunner {
    private final RoomRepository rooms;
    public DemoData(RoomRepository rooms) { this.rooms = rooms; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (rooms.count() != 0) return;
        rooms.saveAllAndFlush(List.of(
            new MeetingRoom("MAPLE-01", "Maple Conference Room", "Floor 1", 12, true),
            new MeetingRoom("CEDAR-02", "Cedar Meeting Room", "Floor 2", 6, true),
            new MeetingRoom("BIRCH-03", "Birch Boardroom", "Floor 2", 18, true),
            new MeetingRoom("WILLOW-04", "Willow Huddle Room", "Floor 1", 4, true),
            new MeetingRoom("PINE-05", "Pine Studio", "Floor 3", 8, true),
            new MeetingRoom("OAK-06", "Oak Training Room", "Floor 3", 30, false)));
    }
}
