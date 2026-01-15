package org.strives.boundary;

import org.eclipse.microprofile.graphql.Description;
import org.eclipse.microprofile.graphql.GraphQLApi;
import org.eclipse.microprofile.graphql.Query;

@GraphQLApi
public class RoomResource {
    @Query("createRoom")
    @Description("create an Room")
    public String createRoom() {
        return "Room created";
    }

    @Query("room")
    @Description("get an Room")
    public String getRoom() {
        return "get room";
    }

    @Query("updateRoom")
    @Description("update an Room")
    public String updateRoom() {
        return "Room updated";
    }

    @Query("deleteRoom")
    @Description("delete an Room")
    public String deleteRoom() {
        return "Room deleted";
    }
}