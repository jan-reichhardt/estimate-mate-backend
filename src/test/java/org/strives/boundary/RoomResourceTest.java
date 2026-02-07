package org.strives.boundary;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

@QuarkusTest
class RoomResourceTest {
    @Test
    void fullRoomLifecycleOverGraphQl() {
        pruneAllRooms();

        Response createRoomResponse = graphQl(
            "mutation($name: String!) { createRoom(name: $name) { id name participantCount users } }",
            Map.of("name", "Sprint 45")
        );

        createRoomResponse.then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.createRoom.name", equalTo("Sprint 45"))
            .body("data.createRoom.participantCount", equalTo(0));

        String roomId = createRoomResponse.jsonPath().getString("data.createRoom.id");

        assertNotNull(roomId);

        Response getRoomResponse = graphQl(
            "query($roomId: String!) { room(roomId: $roomId) { id name participantCount users } }",
            Map.of("roomId", roomId)
        );

        getRoomResponse.then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.room.id", equalTo(roomId))
            .body("data.room.name", equalTo("Sprint 45"));

        Response roomsResponse = graphQl("query { rooms { id name } }", Map.of());

        roomsResponse.then().statusCode(200).body("errors", nullValue());

        List<String> ids = roomsResponse.jsonPath().getList("data.rooms.id");

        assertTrue(ids.contains(roomId));

        graphQl(
            "mutation($roomId: String!, $name: String!) { updateRoom(roomId: $roomId, name: $name) { id name } }",
            Map.of("roomId", roomId, "name", "Sprint 45 Updated")
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.updateRoom.name", equalTo("Sprint 45 Updated"));

        graphQl(
            "mutation($roomId: String!, $userId: String!) { joinRoom(roomId: $roomId, userId: $userId) { id participantCount users } }",
            Map.of("roomId", roomId, "userId", "alice")
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.joinRoom.participantCount", equalTo(1));

        graphQl(
            "mutation($roomId: String!, $userId: String!) { joinRoom(roomId: $roomId, userId: $userId) { participantCount users } }",
            Map.of("roomId", roomId, "userId", "bob")
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.joinRoom.participantCount", equalTo(2));

        graphQl(
            "mutation($roomId: String!, $userId: String!) { leaveRoom(roomId: $roomId, userId: $userId) { participantCount users } }",
            Map.of("roomId", roomId, "userId", "alice")
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.leaveRoom.participantCount", equalTo(1));

        Response lastLeaveResponse = graphQl(
            "mutation($roomId: String!, $userId: String!) { leaveRoom(roomId: $roomId, userId: $userId) { participantCount users } }",
            Map.of("roomId", roomId, "userId", "bob")
        );
        lastLeaveResponse.then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.leaveRoom.participantCount", equalTo(0));

        graphQl(
            "query($roomId: String!) { room(roomId: $roomId) { id } }",
            Map.of("roomId", roomId)
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.room", nullValue());

        Response createForDelete = graphQl(
            "mutation($name: String!) { createRoom(name: $name) { id } }",
            Map.of("name", "Delete Me")
        );
        String deleteRoomId = createForDelete.jsonPath().getString("data.createRoom.id");

        graphQl(
            "mutation($roomId: String!) { deleteRoom(roomId: $roomId) }",
            Map.of("roomId", deleteRoomId)
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.deleteRoom", equalTo(true));

        Response listAfterDelete = graphQl("query { rooms { id } }", Map.of());
        List<String> idsAfterDelete = listAfterDelete.jsonPath().getList("data.rooms.id");

        assertFalse(idsAfterDelete.contains(deleteRoomId));

        Response pruneCandidate = graphQl(
            "mutation($name: String!) { createRoom(name: $name) { id } }",
            Map.of("name", "Prune Me")
        );
        String pruneRoomId = pruneCandidate.jsonPath().getString("data.createRoom.id");

        graphQl(
            "mutation($staleAfterMinutes: Int) { pruneRooms(staleAfterMinutes: $staleAfterMinutes) }",
            Map.of("staleAfterMinutes", 0)
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue())
            .body("data.pruneRooms", equalTo(1));

        graphQl(
            "query($roomId: String!) { room(roomId: $roomId) { id } }",
            Map.of("roomId", pruneRoomId)
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.room", nullValue());
    }

    @Test
    void graphQlValidationPathsReturnErrors() {
        pruneAllRooms();

        graphQl(
            "mutation($name: String!) { createRoom(name: $name) { id } }",
            Map.of("name", " ")
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.createRoom", nullValue());

        graphQl(
            "mutation($roomId: String!, $userId: String!) { joinRoom(roomId: $roomId, userId: $userId) { id } }",
            Map.of("roomId", "missing-room", "userId", "alice")
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.joinRoom", nullValue());

        Response createRoomResponse = graphQl(
            "mutation($name: String!) { createRoom(name: $name) { id } }",
            Map.of("name", "Members")
        );
        String roomId = createRoomResponse.jsonPath().getString("data.createRoom.id");

        graphQl(
            "mutation($roomId: String!, $userId: String!) { leaveRoom(roomId: $roomId, userId: $userId) { id } }",
            Map.of("roomId", roomId, "userId", "alice")
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.leaveRoom", nullValue());

        graphQl(
            "mutation($staleAfterMinutes: Int) { pruneRooms(staleAfterMinutes: $staleAfterMinutes) }",
            Map.of("staleAfterMinutes", -1)
        )
            .then()
            .statusCode(200)
            .body("errors[0].message", equalTo("System error"))
            .body("data.pruneRooms", nullValue());
    }

    private void pruneAllRooms() {
        graphQl(
            "mutation($staleAfterMinutes: Int) { pruneRooms(staleAfterMinutes: $staleAfterMinutes) }",
            Map.of("staleAfterMinutes", 0)
        )
            .then()
            .statusCode(200)
            .body("errors", nullValue());
    }

    private Response graphQl(String query, Map<String, Object> variables) {
        Map<String, Object> payload = new HashMap<>();

        payload.put("query", query);

        if (variables != null && !variables.isEmpty()) {
            payload.put("variables", variables);
        }

        return given()
            .contentType(ContentType.JSON)
            .body(payload)
            .when()
            .post("/graphql");
    }
}
