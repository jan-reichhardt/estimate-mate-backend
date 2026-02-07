# In-Memory Rooms Architecture

## Overview
Version 1 uses a single-process, in-memory design optimized for fast iteration and zero persistence. This supports temporary planning poker sessions where users join and leave rooms without long-term storage.

## Components
- `RoomResource` (`boundary`): GraphQL API layer exposing queries/mutations.
- `RoomService` (`control`): business logic and validation.
- `Room` (`entity`): domain state model.

## Data Flow
1. Client sends GraphQL mutation/query to `/graphql`.
2. `RoomResource` delegates to `RoomService`.
3. `RoomService` updates/reads `ConcurrentHashMap<String, Room>`.
4. Response returns current room state.

## State Model
- Room lifecycle:
  - Created with generated UUID.
  - Users join and leave.
  - Auto-deleted when empty, or manually via `deleteRoom`.
- Pruning:
  - `pruneRooms(staleAfterMinutes)` removes empty or stale rooms.

## Concurrency & Limits
- Global room store uses `ConcurrentHashMap`.
- Room-level mutations are synchronized to keep state consistent.
- Input hardening in `RoomService`:
  - room/user IDs are validated against safe character sets
  - room names reject control characters
  - max lengths are enforced for names and IDs
- Resource guardrails in `RoomService`:
  - max rooms in memory: `500`
  - max users per room: `50`
- Current design is single-node memory only:
  - data disappears on restart
  - not shared across replicas
  - no audit/history retention

## Security Notes
- GraphQL currently exposes business validation failures as generic `"System error"` responses.
- There is no authentication/authorization in v1; any caller can create/join/leave/delete/prune rooms.
- For production, add authn/authz, request rate limiting, and transport-layer security controls at the edge/API gateway.

## Evolution Path (v2+)
- Persist rooms in a database.
- Add room TTL scheduler/cleanup job.
- Add authn/authz for membership and moderation.
- Add WebSocket/subscriptions for real-time room participant updates.
