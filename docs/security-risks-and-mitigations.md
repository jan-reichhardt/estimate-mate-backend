# Security Risks and Mitigations (v1)

## Implemented Mitigations
- Input validation in `RoomService`:
  - required fields must be non-blank
  - `roomId` and `userId` accept only safe character sets
  - room names reject control characters
  - max lengths are enforced for room names and IDs
- Resource exhaustion controls:
  - max rooms in memory: `500`
  - max participants per room: `50`
- Safe state exposure:
  - `Room.getUsers()` returns a defensive copy to prevent external mutation.

## Remaining Risks
- No authentication or authorization:
  - any caller can call GraphQL room mutations.
- No rate limiting:
  - repeated requests could still cause load pressure.
- Generic GraphQL errors:
  - clients receive `"System error"` for validation failures, which is not ideal UX.

## Recommended Next Steps
1. Add authn/authz (JWT or session-based) and room-level authorization checks.
2. Add API gateway or Quarkus-level rate limiting and request-size limits.
3. Add structured error mapping for GraphQL business validation errors.
4. Add operational monitoring:
   - request latency/error metrics
   - room count and participant count metrics
   - alerting when room-capacity thresholds are approached.
