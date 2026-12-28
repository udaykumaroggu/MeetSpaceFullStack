# MeetSpace — Project report

## Problem statement
Shared meeting rooms are frequently reserved through manual calendars or messages, causing duplicate bookings and limited visibility. MeetSpace provides one workspace reservation system to browse and reserve rooms, with administrative management.

## Implementation summary
The application uses a React frontend and Spring Boot REST API. The React client includes a dashboard, reusable components, controlled forms, hash routing, protected routes, Context-based authentication state, loading/error/empty states, search, filtering, sorting, and server pagination. The backend implements layered controllers, DTOs, validated requests, service transactions, Spring Data JPA repositories and relational persistence. Users sign in using Spring Security, BCrypt password hashing and JWT bearer tokens. USER and ADMIN roles restrict administrative features; individual booking ownership is verified at the service layer. Room locks and per-user idempotency keys protect reservation consistency.

## Entity relationships
- APP_USERS (1) → (N) ROOM_BOOKINGS: owner identity and role.
- MEETING_ROOMS (1) → (N) ROOM_BOOKINGS: reservable room, location, capacity, active status.
- Primary and foreign keys, unique email/room code, status/role/capacity constraints and appropriate indexes are created by Flyway.

## Key workflows
1. Register a USER; login and obtain JWT.
2. Browse active rooms or search names, sort and filter.
3. Fill reservation form, check availability, submit a protected request.
4. View personal reservations, filter and cancel future bookings.
5. Admin login: access global dashboard, room CRUD and all reservations.

## Testing
Frontend unit tests cover validation and mocked HTTP integration. Browser smoke test uses mock API responses for frontend workflows. Backend integration tests exercise real BCrypt authentication, JWT tampering/expiry, restrictions, and booking isolation when executed with Maven. Postman collection demonstrates protected API scenarios.

## Submission
The source is structured as a GitHub-ready monorepo with README, migration scripts, test suite, CI workflow and Postman collection. The actual GitHub repository must be published using the instructions in README.

## Limitations
Educational local application. No production audit, MFA, email verification or refresh-token flow. Tokens remain in React memory only. See VALIDATION.md for executed and pending checks.
