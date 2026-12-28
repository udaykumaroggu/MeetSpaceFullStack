# MeetSpace — Full-stack meeting room reservations

MeetSpace solves a common workplace problem: employees need to find suitable meeting rooms and book them without double-booking a shared space. A responsive React dashboard consumes a secured Spring Boot REST API. The application stores users, rooms and reservations in a relational database.

## Project features

- Register and sign in, with BCrypt password hashing and time-limited JWT bearer tokens.
- Access-controlled USER and ADMIN accounts; users can only see/cancel their own reservations, administrators can manage all rooms and bookings.
- Dashboard with actual database counts and upcoming reservations.
- Search meeting rooms by name; filter active/inactive rooms; sort by capacity/name; server-side pagination.
- Reserve rooms with date/time, attendee count, availability checks and server-side overlap prevention.
- Filter booking history by status/date, sort, paginate and cancel upcoming bookings.
- Administrator room creation, editing, activation/deactivation, deletion when there is no booking history, and global statistics.
- Responsive layouts, reusable functional React components, hash-based client-side routing, Context and Hooks for state, controlled forms, client/server validation, asynchronous fetch and JSON error handling.
- Spring Data JPA/Hibernate, Flyway migrations, H2 file persistence, and optional PostgreSQL profile.
- GitHub workflow, Postman collection, Java and JavaScript tests.

## Requirements

- Java JDK 17 or newer
- Apache Maven 3.9+
- Node.js 22 LTS or newer (Node 20.19+ also supported by the frontend)
- VS Code or another IDE
- Internet on the first run to install Maven and npm dependencies

## Run in Windows / VS Code

Extract the ZIP. Open the **MeetSpaceFullStack** folder in VS Code (you should see `backend` and `frontend`).

### Terminal 1 — start Spring Boot

From the project root:

```powershell
cd backend
java -version
```

The first time you start the app, create an administrator using a password **you choose**:

```powershell
$env:APP_ADMIN_EMAIL = "admin@meetspace.local"
$pw = Read-Host "Choose an admin password (at least 12 characters)" -AsSecureString
$env:APP_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $pw).Password
```

Run:

```powershell
mvn spring-boot:run
```

If Maven is not recognized (as with the earlier assignments), use:

```powershell
& "$env:USERPROFILE\maven\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
```

Replace this path if Maven is installed elsewhere. The backend runs at **http://localhost:8084**. Confirm **http://localhost:8084/actuator/health** returns UP. Keep this terminal running.

### Terminal 2 — start React

Open another VS Code terminal **at the MeetSpaceFullStack root**:

```powershell
cd frontend
npm install
npm run dev
```

If the PowerShell execution policy blocks npm.ps1, run `npm.cmd install` and `npm.cmd run dev` instead.

Open **http://localhost:5173** in Chrome or Edge.

> Do not open index.html directly or use VS Code Live Server; React needs Vite. Both terminals must stay running.

### See working output

1. The React login screen is displayed.
2. Click **Create an account**. Enter a valid email, name and a new password of at least 12 characters (maximum 72 UTF-8 bytes). New registrations always receive the USER role.
3. The dashboard displays six demo meeting rooms in total (five active and one inactive), no initial bookings, and real counts from the database.
4. Open Meeting rooms, search or filter, select Reserve room, provide meeting purpose and future meeting times, then check availability and confirm.
5. View or cancel your reservation in My reservations.
6. Sign out and sign in with `admin@meetspace.local` and the password you chose in Terminal 1.
7. The admin sidebar shows **Manage rooms**. Create/edit/delete rooms and view all bookings. The global summary is protected on the backend.

The database is generated automatically as `backend/meetspace-fullstack-db.mv.db`. Data remains after restarting. No passwords, JWTs or database file are distributed. On later runs you do not need to supply the admin password again unless using a fresh database; supplying new credentials does not reset an existing administrator password. Remove the password environment variable after stopping the server: `Remove-Item Env:APP_ADMIN_PASSWORD -ErrorAction SilentlyContinue`.

Sign-in state is stored only in React memory; refreshing the browser page or closing it requires signing in again. Tokens expire after 15 minutes by default. Clicking Sign out discards the token in the browser; it does not revoke a stolen token.

## Architecture

```text
React (Vite :5173)
  | same-origin /api proxy, JSON + Authorization bearer token
  v
Spring Security -> REST Controllers -> Services -> JPA Repositories
                       | validation       | transaction + ownership
                       v                  v
                   DTO / errors    H2 database / Flyway
```

Vite proxies `/api` and `/actuator` to `http://127.0.0.1:8084`. No permissive cross-origin policy is needed for this local setup. Production should serve the built frontend and proxy the API through one HTTPS origin. The Vite dev/preview servers are for development/testing, not production hosting. Backend default bind address is loopback. Do not expose the demo directly to the public internet.

## Folder structure

```text
MeetSpaceFullStack/
  frontend/
    index.html
    package.json
    vite.config.js
    src/
      main.jsx               app, route guards, navigation
      router.jsx             hash-based route management
      auth.jsx               AuthContext, JWT memory, expiry
      api.js                 fetch client and error mapping
      hooks.js               async loading/search hooks
      validation.js          frontend validation/date tools
      AuthPage.jsx           registration and login
      Dashboard.jsx          dashboard and counts
      Rooms.jsx              listing/search/filter
      BookRoom.jsx           availability and reservation form
      Bookings.jsx           reservation history and cancellation
      AdminRooms.jsx         admin CRUD
      components.jsx         reusable UI
      styles.css             responsive visual design
    tests/                   frontend policy/API unit tests & mock UI smoke
  backend/
    pom.xml
    src/main/java/com/meetspace/
      controller/    service/     repository/
      model/         dto/         security/
      config/        exception/
    src/main/resources/       DB settings and migrations
    src/test/java/            JUnit and MockMvc tests
  docs/
    MeetSpace.postman_collection.json
    PROJECT_REPORT.md
    VALIDATION.md
  .github/workflows/ci.yml
  .gitignore
  README.md
```

## API endpoints

Base: `http://localhost:8084/api/v1`

| Method | Endpoint | Permissions |
|---|---|---|
| POST | /auth/register | Public |
| POST | /auth/login | Public |
| GET | /auth/me | USER / ADMIN |
| GET | /rooms | USER / ADMIN |
| GET | /rooms/{id} | USER / ADMIN |
| GET | /rooms/{id}/availability | USER / ADMIN |
| POST | /rooms | ADMIN |
| PUT | /rooms/{id} | ADMIN |
| DELETE | /rooms/{id} | ADMIN |
| POST | /bookings | USER / ADMIN, own identity |
| GET | /bookings | USER: own, ADMIN: all |
| GET | /bookings/{id} | USER: own, ADMIN: all |
| PATCH | /bookings/{id}/status | USER: own, ADMIN: all |
| GET | /summary | ADMIN |

Room query parameters: `search`, `active`, `page`, `size`, `sort`, `direction`.
Booking query parameters: `status`, `roomId`, `startsFrom`, `startsBefore`, `page`, `size`, `sort`, `direction`.
Room availability: `startsAt`, `endsAt`, `attendees`. Date-times use UTC ISO-8601 on the API; the browser converts local input.
Missing/invalid tokens yield 401, missing role or wrong owner yields 403, validation failure 400, duplicate or booking conflict 409, missing resource 404.

For direct API testing, import `docs/MeetSpace.postman_collection.json`. Set the local adminPassword variable to your chosen password, run the collection in order and do not export/sync credentials.

## Tests and builds

Frontend, from `frontend`:

```powershell
npm test
npm run build
npm run preview
```

The preview server runs on port 4173 and also proxies the backend. For optional mocked browser tests, install browser binaries and run the smoke script while preview is running:

```powershell
npx playwright install chromium
npm run test:ui
```

The smoke test uses intercepted fixture responses, not a running database. For end-to-end confirmation, use the application with the real backend and run the Postman collection.

Backend, from `backend`:

```powershell
mvn clean test
mvn clean package
java -jar target/meetspace-fullstack.jar
```

Use the Maven fallback path if necessary. Java tests use an isolated in-memory H2 database, not the live local file. See [validation record](docs/VALIDATION.md) for which checks were executed here.

## Security and deployment notes

- BCrypt (cost 12), 12-character minimum for new passwords, length bounded to 72 UTF-8 bytes.
- JWT signed with HS256, random local startup key if not configured, default 15-minute lifetime, issuer/audience/timestamp/active-user role validation. Backend denies unauthorized operations independent of React route guards. No passwords or tokens are saved in browser storage.
- Admin account is bootstrapped only when supplied locally through environment variables. Public registration cannot create admins. Booking ownership comes from authenticated identity, not client-supplied user IDs.
- CSRF disabled because authentication uses explicit bearer headers only, not cookie or session authentication.
- Transactions and room row locks guard against overlapping confirmed reservations. Booking idempotency keys are per user.
- Local fixed-window rate limiting, standardized JSON errors and no-cache API responses.
- To deploy, use HTTPS, managed random Base64 signing key (32+ random bytes), a production database, updated and audited dependencies, distributed rate limiting, account recovery/MFA as appropriate, monitoring, and a security review. Use `JWT_SECRET_BASE64` and `JWT_REQUIRE_CONFIGURED_SECRET=true` to require a configured key. Do not commit real secrets. React tokens disappear on page reload; no refresh token or immediate revocation endpoint is implemented.
- Optional backend PostgreSQL profile requires `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET_BASE64`; the optional backend Dockerfile is supplied. Neither is required for local development.

## Upload to GitHub

Create an empty public or private repository named **MeetSpaceFullStack** on GitHub. Open a terminal at the project root (not inside frontend/backend). The application does not publish itself.

```powershell
git init
git add .
git commit -m "Build React and Spring Boot meeting room reservation application"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/MeetSpaceFullStack.git
git push -u origin main
```

If origin already exists:

```powershell
git remote set-url origin https://github.com/YOUR_USERNAME/MeetSpaceFullStack.git
git push -u origin main
```

Use your actual GitHub username; submit the repository URL after the push succeeds. The GitHub Actions CI workflow runs frontend tests/build and backend tests whenever code is pushed. `node_modules`, `dist`, `target`, local database files and secrets are ignored. Commit the generated frontend package-lock.json after the first successful npm install for repeatable installs.
