package org.strives.control;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Pattern;

import jakarta.enterprise.context.ApplicationScoped;

import org.strives.entity.Room;

@ApplicationScoped
public class RoomService {
    private static final Pattern SAFE_ROOM_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern SAFE_USER_ID_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");

    private final ConcurrentMap<String, Room> rooms = new ConcurrentHashMap<>();
    private final int maxRooms;
    private final int maxUsersPerRoom;
    private final int maxRoomNameLength;
    private final int maxRoomIdLength;
    private final int maxUserIdLength;

    public RoomService() {
        this(500, 50, 80, 64, 64);
    }

    RoomService(int maxRooms, int maxUsersPerRoom, int maxRoomNameLength, int maxRoomIdLength, int maxUserIdLength) {
        this.maxRooms = maxRooms;
        this.maxUsersPerRoom = maxUsersPerRoom;
        this.maxRoomNameLength = maxRoomNameLength;
        this.maxRoomIdLength = maxRoomIdLength;
        this.maxUserIdLength = maxUserIdLength;
    }

    public Room createRoom(String name) {
        if (rooms.size() >= maxRooms) {
            throw new IllegalStateException("Room capacity reached");
        }

        String normalizedName = normalizeRoomName(name);
        Instant now = Instant.now();
        Room room = new Room(UUID.randomUUID().toString(), normalizedName, now);

        rooms.put(room.getId(), room);

        return room;
    }

    public Room getRoom(String roomId) {
        return findRoomOrThrow(roomId);
    }

    public List<Room> listRooms() {
        return rooms
            .values()
            .stream()
            .sorted(Comparator.comparing(Room::getCreatedAtInstant).thenComparing(Room::getId))
            .toList();
    }

    public Room updateRoom(String roomId, String name) {
        String normalizedRoomId = normalizeRoomId(roomId);
        String normalizedName = normalizeRoomName(name);
        Room room = findRoomOrThrow(normalizedRoomId);

        room.rename(normalizedName, Instant.now());

        return room;
    }

    public boolean deleteRoom(String roomId) {
        String normalizedRoomId = normalizeRoomId(roomId);

        return rooms.remove(normalizedRoomId) != null;
    }

    public Room joinRoom(String roomId, String userId) {
        Room room = findRoomOrThrow(roomId);
        String normalizedUserId = normalizeUserId(userId);

        room.addUser(normalizedUserId, Instant.now(), maxUsersPerRoom);

        return room;
    }

    public Room leaveRoom(String roomId, String userId) {
        Room room = findRoomOrThrow(roomId);
        String normalizedUserId = normalizeUserId(userId);

        if (!room.hasUser(normalizedUserId)) {
            throw new IllegalArgumentException("User is not part of room: " + normalizedUserId);
        }

        room.removeUser(normalizedUserId, Instant.now());

        if (room.isEmpty()) {
            rooms.remove(room.getId(), room);
        }

        return room;
    }

    public int pruneRooms(Integer staleAfterMinutes) {
        int threshold = staleAfterMinutes == null ? 60 : staleAfterMinutes;

        if (threshold < 0) {
            throw new IllegalArgumentException("staleAfterMinutes must be >= 0");
        }

        Instant cutoff = Instant.now().minus(Duration.ofMinutes(threshold));

        int deleted = 0;

        for (Room room : rooms.values()) {
            if (room.isEmpty() || !room.getLastActivityAt().isAfter(cutoff)) {
                if (rooms.remove(room.getId(), room)) {
                    deleted++;
                }
            }
        }

        return deleted;
    }

    private Room findRoomOrThrow(String roomId) {
        String normalizedRoomId = normalizeRoomId(roomId);
        Room room = rooms.get(normalizedRoomId);

        if (room == null) {
            throw new IllegalArgumentException("Room not found: " + normalizedRoomId);
        }

        return room;
    }

    private String normalizeRoomName(String value) {
        String normalized = normalizeRequired("name", value);
        validateMaxLength("name", normalized, maxRoomNameLength);
        validateNoControlChars("name", normalized);
        return normalized;
    }

    private String normalizeRoomId(String value) {
        String normalized = normalizeRequired("roomId", value);
        validateMaxLength("roomId", normalized, maxRoomIdLength);
        if (!SAFE_ROOM_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("roomId contains unsupported characters");
        }
        return normalized;
    }

    private String normalizeUserId(String value) {
        String normalized = normalizeRequired("userId", value);
        validateMaxLength("userId", normalized, maxUserIdLength);
        if (!SAFE_USER_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("userId contains unsupported characters");
        }
        return normalized;
    }

    private String normalizeRequired(String fieldName, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must be provided");
        }
        return value.trim();
    }

    private void validateMaxLength(String fieldName, String value, int limit) {
        if (value.length() > limit) {
            throw new IllegalArgumentException(fieldName + " is too long");
        }
    }

    private void validateNoControlChars(String fieldName, String value) {
        if (value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(fieldName + " contains unsupported characters");
        }
    }
}
