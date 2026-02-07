package org.strives.entity;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

public class Room {
    private final String id;
    private String name;
    private final Instant createdAt;
    private Instant lastActivityAt;
    private final Set<String> users = new LinkedHashSet<>();

    public Room(String id, String name, Instant now) {
        this.id = id;
        this.name = name;
        this.createdAt = now;
        this.lastActivityAt = now;
    }

    public synchronized void rename(String newName, Instant now) {
        this.name = newName;
        this.lastActivityAt = now;
    }

    public synchronized void addUser(String userId, Instant now, int maxUsers) {
        if (!users.contains(userId) && users.size() >= maxUsers) {
            throw new IllegalStateException("Room reached participant limit");
        }

        users.add(userId);
        this.lastActivityAt = now;
    }

    public synchronized void removeUser(String userId, Instant now) {
        users.remove(userId);
        this.lastActivityAt = now;
    }

    public synchronized boolean hasUser(String userId) {
        return users.contains(userId);
    }

    public synchronized boolean isEmpty() {
        return users.isEmpty();
    }

    public String getId() {
        return id;
    }

    public synchronized String getName() {
        return name;
    }

    public String getCreatedAt() {
        return createdAt.toString();
    }

    public Instant getCreatedAtInstant() {
        return createdAt;
    }

    public synchronized Instant getLastActivityAt() {
        return lastActivityAt;
    }

    public synchronized Set<String> getUsers() {
        return new LinkedHashSet<>(users);
    }

    public synchronized int getParticipantCount() {
        return users.size();
    }
}
