package org.strives.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import org.strives.entity.Room;

@QuarkusTest
class RoomServiceTest {
    @Test
    void createRoomTrimsNameAndInitializesRoom() {
        RoomService service = new RoomService();

        Room room = service.createRoom("  Sprint 44  ");

        assertEquals("Sprint 44", room.getName());
        assertFalse(room.getId().isBlank());
        assertTrue(room.isEmpty());
    }

    @Test
    void createRoomRejectsMissingName() {
        RoomService service = new RoomService();

        IllegalArgumentException blank = assertThrows(IllegalArgumentException.class, () -> service.createRoom(" "));

        assertEquals("name must be provided", blank.getMessage());

        IllegalArgumentException nullName = assertThrows(IllegalArgumentException.class, () -> service.createRoom(null));

        assertEquals("name must be provided", nullName.getMessage());
    }

    @Test
    void listRoomsIsDeterministicAndContainsCreatedRooms() {
        RoomService service = new RoomService();
        Room first = service.createRoom("First");
        Room second = service.createRoom("Second");

        List<Room> rooms = service.listRooms();

        assertEquals(2, rooms.size());
        assertEquals(first.getId(), rooms.get(0).getId());
        assertEquals(second.getId(), rooms.get(1).getId());
    }

    @Test
    void getRoomRejectsMissingRoom() {
        RoomService service = new RoomService();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.getRoom("missing-room"));

        assertEquals("Room not found: missing-room", error.getMessage());
    }

    @Test
    void updateRoomRenamesAndValidatesInput() {
        RoomService service = new RoomService();
        Room room = service.createRoom("Old Name");

        Room renamed = service.updateRoom(room.getId(), "  New Name  ");

        assertEquals("New Name", renamed.getName());

        IllegalArgumentException missingRoomId = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateRoom(" ", "X"));

        assertEquals("roomId must be provided", missingRoomId.getMessage());

        IllegalArgumentException missingName = assertThrows(
                IllegalArgumentException.class,
                () -> service.updateRoom(room.getId(), " "));

        assertEquals("name must be provided", missingName.getMessage());
    }

    @Test
    void deleteRoomReturnsTrueWhenDeletedAndFalseWhenMissing() {
        RoomService service = new RoomService();
        Room room = service.createRoom("To Delete");

        assertTrue(service.deleteRoom(room.getId()));
        assertFalse(service.deleteRoom(room.getId()));

        IllegalArgumentException missingRoomId = assertThrows(IllegalArgumentException.class, () -> service.deleteRoom(" "));

        assertEquals("roomId must be provided", missingRoomId.getMessage());
    }

    @Test
    void joinRoomAddsUserAndIsIdempotentForDuplicates() {
        RoomService service = new RoomService();
        Room room = service.createRoom("Sprint");

        Room joined = service.joinRoom(room.getId(), "  alice  ");

        assertTrue(joined.hasUser("alice"));
        assertEquals(1, joined.getParticipantCount());

        Room joinedAgain = service.joinRoom(room.getId(), "alice");

        assertEquals(1, joinedAgain.getParticipantCount());

        IllegalArgumentException blankUser = assertThrows(
                IllegalArgumentException.class,
                () -> service.joinRoom(room.getId(), " "));

        assertEquals("userId must be provided", blankUser.getMessage());

        IllegalArgumentException invalidUser = assertThrows(
                IllegalArgumentException.class,
                () -> service.joinRoom(room.getId(), "alice<script>"));
        assertEquals("userId contains unsupported characters", invalidUser.getMessage());
    }

    @Test
    void leaveRoomRemovesUserAndDeletesWhenLastParticipantLeaves() {
        RoomService service = new RoomService();
        Room room = service.createRoom("Sprint");

        service.joinRoom(room.getId(), "alice");
        service.joinRoom(room.getId(), "bob");

        Room stillAlive = service.leaveRoom(room.getId(), "alice");

        assertEquals(1, stillAlive.getParticipantCount());

        Room nowEmpty = service.leaveRoom(room.getId(), "bob");

        assertTrue(nowEmpty.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.getRoom(room.getId()));
    }

    @Test
    void leaveRoomRejectsNonMembersAndInvalidInput() {
        RoomService service = new RoomService();
        Room room = service.createRoom("Sprint");

        service.joinRoom(room.getId(), "alice");

        IllegalArgumentException nonMember = assertThrows(
                IllegalArgumentException.class,
                () -> service.leaveRoom(room.getId(), "bob"));

        assertEquals("User is not part of room: bob", nonMember.getMessage());

        IllegalArgumentException blankUser = assertThrows(
                IllegalArgumentException.class,
                () -> service.leaveRoom(room.getId(), " "));

        assertEquals("userId must be provided", blankUser.getMessage());
    }

    @Test
    void pruneRoomsRemovesEmptyOrStaleRoomsAndValidatesInput() {
        RoomService service = new RoomService();
        Room emptyRoom = service.createRoom("Empty");
        Room activeRoom = service.createRoom("Active");

        service.joinRoom(activeRoom.getId(), "alice");

        int removedEmpty = service.pruneRooms(60);

        assertEquals(1, removedEmpty);
        assertThrows(IllegalArgumentException.class, () -> service.getRoom(emptyRoom.getId()));
        assertEquals(activeRoom.getId(), service.getRoom(activeRoom.getId()).getId());

        int removedStale = service.pruneRooms(0);

        assertEquals(1, removedStale);
        assertThrows(IllegalArgumentException.class, () -> service.getRoom(activeRoom.getId()));

        IllegalArgumentException invalidThreshold = assertThrows(
                IllegalArgumentException.class,
                () -> service.pruneRooms(-1));

        assertEquals("staleAfterMinutes must be >= 0", invalidThreshold.getMessage());
    }

    @Test
    void pruneRoomsUsesDefaultThresholdWhenNull() {
        RoomService service = new RoomService();
        Room emptyRoom = service.createRoom("Empty");

        int removed = service.pruneRooms(null);

        assertEquals(1, removed);
        assertThrows(IllegalArgumentException.class, () -> service.getRoom(emptyRoom.getId()));
    }

    @Test
    void securityValidationRejectsInvalidRoomIdAndName() {
        RoomService service = new RoomService();

        IllegalArgumentException invalidRoomId = assertThrows(
                IllegalArgumentException.class,
                () -> service.getRoom("../etc/passwd"));
        assertEquals("roomId contains unsupported characters", invalidRoomId.getMessage());

        IllegalArgumentException longName = assertThrows(
                IllegalArgumentException.class,
                () -> service.createRoom("a".repeat(81)));
        assertEquals("name is too long", longName.getMessage());

        IllegalArgumentException controlChars = assertThrows(
                IllegalArgumentException.class,
                () -> service.createRoom("Sprint\n42"));
        assertEquals("name contains unsupported characters", controlChars.getMessage());
    }

    @Test
    void capacityLimitsAreEnforced() {
        RoomService limited = new RoomService(2, 1, 80, 64, 64);

        Room room1 = limited.createRoom("One");
        limited.createRoom("Two");
        IllegalStateException roomLimit = assertThrows(IllegalStateException.class, () -> limited.createRoom("Three"));
        assertEquals("Room capacity reached", roomLimit.getMessage());

        limited.joinRoom(room1.getId(), "alice");
        IllegalStateException participantLimit = assertThrows(
                IllegalStateException.class,
                () -> limited.joinRoom(room1.getId(), "bob"));
        assertEquals("Room reached participant limit", participantLimit.getMessage());
    }
}
