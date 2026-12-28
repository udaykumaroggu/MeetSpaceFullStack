# Validation and testing record

## Executed here
- React/Vite production build: PASS (40 modules transformed; frontend JavaScript and CSS compiled).
- Node.js frontend unit tests: PASS (5/5 suites' tests: registration, booking date/capacity, room validation, bearer/idempotency API headers and server error mapping).
- Java 17 source syntax parser: PASS (37 backend source and test files).
- Maven XML, application YAML, GitHub workflow YAML, package JSON and 25-request Postman collection JSON parsed: PASS.
- ZIP integrity checked before delivery.

## Not executed here
- Full Spring Boot Maven build and real-database MockMvc tests: Maven and Spring dependencies were unavailable. Java syntax parsing alone is not a successful Maven build.
- Browser smoke test: browser launch failed because the environment has no usable Chromium executable. Test script is provided for local execution. No browser visual inspection or real frontend-to-backend end-to-end verification was completed here.
- Postman collection against the live server, optional PostgreSQL and Docker deployment.
- GitHub Actions: workflow is included but no remote repository was created or pushed.

Run frontend npm install, npm test, npm run build, start the development server, and start the backend using the README instructions. Then verify the UI workflow with a real user and admin account. Run mvn clean test from backend. The optional mocked browser smoke test can be run once you install Playwright Chromium and start the preview server. It checks registration and login, search, role route guard, availability/reservation/cancellation, admin room CRUD and mobile navigation, without accessing the Spring Boot database.

The frontend build was tested using available installed React/Vite dependencies (React 19.3.1, Vite 6.4.6). Dependency folders and generated build outputs are excluded; the recipient should install dependencies and commit package-lock.json for reproducibility.
