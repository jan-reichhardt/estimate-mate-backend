package org.strives.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Set;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class RoomTest {
    @Test
    void constructorExposesInitialState() {
        Instant now = Instant.parse("2026-01-01T10:15:30Z");
        Room room = new Room("room-1", "Sprint Planning", now);

        assertEquals("room-1", room.getId());
        assertEquals("Sprint Planning", room.getName());
        assertEquals(now, Instant.parse(room.getCreatedAt()));
        assertEquals(now, room.getLastActivityAt());
        assertEquals(0, room.getParticipantCount());
        assertTrue(room.getUsers().isEmpty());
        assertTrue(room.isEmpty());
        assertFalse(room.hasUser("alice"));
    }

    @Test
    void roomLifecycleUpdatesUsersAndActivity() {
        Instant created = Instant.parse("2026-01-01T10:15:30Z");
        Room room = new Room("room-2", "Backlog", created);
        Instant renamedAt = created.plusSeconds(5);

        room.rename("Backlog Refinement", renamedAt);

        assertEquals("Backlog Refinement", room.getName());
        assertEquals(renamedAt, room.getLastActivityAt());

        Instant firstJoin = created.plusSeconds(10);

        room.addUser("alice", firstJoin, 50);

        assertTrue(room.hasUser("alice"));
        assertFalse(room.isEmpty());
        assertEquals(1, room.getParticipantCount());
        assertEquals(firstJoin, room.getLastActivityAt());

        Instant secondJoin = created.plusSeconds(20);

        room.addUser("bob", secondJoin, 50);

        assertTrue(room.hasUser("bob"));
        assertEquals(2, room.getParticipantCount());
        assertEquals(secondJoin, room.getLastActivityAt());

        Instant firstLeave = created.plusSeconds(30);

        room.removeUser("alice", firstLeave);

        assertFalse(room.hasUser("alice"));
        assertTrue(room.hasUser("bob"));
        assertEquals(1, room.getParticipantCount());
        assertEquals(firstLeave, room.getLastActivityAt());

        Instant secondLeave = created.plusSeconds(40);

        room.removeUser("bob", secondLeave);

        assertFalse(room.hasUser("bob"));
        assertTrue(room.isEmpty());
        assertEquals(0, room.getParticipantCount());
        assertEquals(secondLeave, room.getLastActivityAt());
    }

    @Test
    void usersGetterDoesNotExposeInternalMutableState() {
        Instant now = Instant.parse("2026-01-01T10:15:30Z");
        Room room = new Room("room-3", "Isolation", now);

        room.addUser("alice", now.plusSeconds(1), 50);

        Set<String> detachedUsers = room.getUsers();

        detachedUsers.clear();

        assertTrue(room.hasUser("alice"));
        assertEquals(1, room.getParticipantCount());
    }

    @Test
    void addUserRespectsParticipantLimit() {
        Instant now = Instant.parse("2026-01-01T10:15:30Z");
        Room room = new Room("room-4", "Capacity", now);
        room.addUser("alice", now.plusSeconds(1), 1);

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> room.addUser("bob", now.plusSeconds(2), 1));
        assertEquals("Room reached participant limit", error.getMessage());
    }
}
