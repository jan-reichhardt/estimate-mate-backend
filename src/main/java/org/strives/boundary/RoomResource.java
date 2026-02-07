package org.strives.boundary;

import org.eclipse.microprofile.graphql.Description;
import org.eclipse.microprofile.graphql.GraphQLApi;
import org.eclipse.microprofile.graphql.Mutation;
import org.eclipse.microprofile.graphql.Name;
import org.eclipse.microprofile.graphql.Query;
import org.strives.control.RoomService;
import org.strives.entity.Room;

import jakarta.inject.Inject;

import java.util.List;

@GraphQLApi
public class RoomResource {
    @Inject
    RoomService roomService;

    @Mutation("createRoom")
    @Description("Create a planning poker room.")
    public Room createRoom(@Name("name") String name) {
        return roomService.createRoom(name);
    }

    @Query("room")
    @Description("Fetch a room by id.")
    public Room getRoom(@Name("roomId") String roomId) {
        return roomService.getRoom(roomId);
    }

    @Query("rooms")
    @Description("List all active in-memory rooms.")
    public List<Room> rooms() {
        return roomService.listRooms();
    }

    @Mutation("updateRoom")
    @Description("Rename a room.")
    public Room updateRoom(@Name("roomId") String roomId, @Name("name") String name) {
        return roomService.updateRoom(roomId, name);
    }

    @Mutation("deleteRoom")
    @Description("Delete a room manually.")
    public boolean deleteRoom(@Name("roomId") String roomId) {
        return roomService.deleteRoom(roomId);
    }

    @Mutation("joinRoom")
    @Description("Join a user to an existing room.")
    public Room joinRoom(@Name("roomId") String roomId, @Name("userId") String userId) {
        return roomService.joinRoom(roomId, userId);
    }

    @Mutation("leaveRoom")
    @Description("Leave a room. Empty rooms are automatically deleted.")
    public Room leaveRoom(@Name("roomId") String roomId, @Name("userId") String userId) {
        return roomService.leaveRoom(roomId, userId);
    }

    @Mutation("pruneRooms")
    @Description("Delete empty or stale rooms from memory.")
    public int pruneRooms(@Name("staleAfterMinutes") Integer staleAfterMinutes) {
        return roomService.pruneRooms(staleAfterMinutes);
    }
}
