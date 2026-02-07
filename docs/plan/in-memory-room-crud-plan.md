# In-Memory Room CRUD Plan (v1)

## Goal
Deliver GraphQL room management for planning poker with no database dependency. Rooms are temporary and live only in backend memory.

## Scope
- Add CRUD for rooms: `createRoom`, `room`, `updateRoom`, `deleteRoom`.
- Add collaboration actions: `joinRoom`, `leaveRoom`.
- Add memory cleanup action: `pruneRooms(staleAfterMinutes)`.
- Keep behavior restart-safe by design (all state lost on backend restart).

## Implementation Steps
1. Create a `RoomService` (`@ApplicationScoped`) backed by `ConcurrentHashMap`.
2. Introduce domain object:
   - `Room`: id, name, participants, activity timestamps.
3. Replace placeholder GraphQL endpoint logic in `RoomResource` with real service calls.
4. Enforce validation:
   - Required IDs and names must be non-blank.
   - IDs must use safe characters and bounded length.
   - Room names must avoid control characters and oversized payloads.
5. Add resource guardrails:
   - Maximum number of rooms in memory.
   - Maximum number of participants per room.
6. Add tests for lifecycle and guardrails:
   - create/join/leave/autodelete
   - prune stale rooms
   - reject leave by non-member
   - reject unsafe/oversized inputs and capacity overflows
7. Provide Postman collection for manual API validation.

## Acceptance Criteria
- CRUD and collaboration mutations return live in-memory room state.
- Last participant leaving a room removes it from memory.
- Unsafe inputs are rejected with validation errors.
- Memory growth is bounded by explicit room/user limits.
- No database or external storage added.
- Tests pass with `mvn test`.
