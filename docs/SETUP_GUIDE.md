# Local development

[Project guide](PROJECT_DOCUMENTATION.md) · [API examples](API_REFERENCE.md) · [Persistent setup](DEPLOYMENT.md)

Use JDK 21, the included Maven 3.9.9 wrapper and Node.js 22.12+ or 24 with npm. The first installation needs access to Maven Central and the npm registry. Run `java -version`, `node --version` and `npm --version` first.

## Start with disposable data

In one terminal from the repository root run the following. Use `mvnw.cmd` in Windows Command Prompt.

```sh
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

The server defaults to port 8080. The dev profile creates tables with Hibernate, seeds cities and uses an ephemeral signing key unless you supply one. Clear inherited database environment variables before launch. **Never point dev at a database you want to keep.** The server drops its dev schema at shutdown.

In another terminal from the root run the following.

```sh
cd frontend
npm ci
npm run dev
```

Open [the client](http://localhost:5173). Keep the working directory at `frontend` for Tailwind. Use localhost consistently. Stop each process with Ctrl+C. The API does not automatically load a root .env file when started directly with Maven or Java.

## Configuration reference

| Setting | Meaning |
| --- | --- |
| SPRING_PROFILES_ACTIVE | dev for disposable H2, prod for PostgreSQL. Tests select test. Without dev/test, supply database settings and signing secret. |
| DB_URL, DB_USERNAME, DB_PASSWORD | JDBC URL and credentials. Compose derives these from POSTGRES_DB, POSTGRES_USER and POSTGRES_PASSWORD unless overridden. |
| DB_DRIVER, JPA_DIALECT | Direct Java launch overrides. Default PostgreSQL driver and dialect, H2 equivalents in dev. |
| JWT_SECRET | Supply high-entropy signing material outside dev/test. Generate with `openssl rand -hex 32`. Never commit its output. |
| JWT_ACCESS_EXPIRATION_SECONDS, JWT_REFRESH_EXPIRATION_DAYS | Defaults 900 seconds and 30 days. |
| REFRESH_COOKIE_NAME, REFRESH_COOKIE_SECURE | Default quicklift_refresh. Secure defaults true, dev defaults false, prod forces true. The cookie path is /api/v1/auth. |
| CORS_ALLOWED_ORIGINS | Comma-separated exact origins for HTTP and sockets. Direct launch defaults to localhost ports 5173 and 3000 over HTTP. Compose defaults to 5173. |
| ADMIN_USERNAME, ADMIN_EMAIL, ADMIN_PASSWORD | Optional bootstrap, all three required. Creates the user only if the username is absent. Remove after provisioning. |
| FRONTEND_SUCCESS_URL | Google success redirect. Defaults to http://localhost:5173. The frontend-error-url property is declared but has no custom failure handler. |
| SWAGGER_UI_ENABLED, OPENAPI_ENABLED | Default false outside dev. Dev enables both. Keep them disabled for public deployments. |
| FLYWAY_BASELINE_ON_MIGRATE | Direct prod profile defaults true. Compose defaults false. See [schema adoption](DATABASE_DESIGN.md). |
| VITE_API_BASE_URL, VITE_WS_BASE_URL | Public build settings. Default http://localhost:8080 and http://localhost:8080/ws. Use HTTP(S) for SockJS. No /api/v1 in the base. |
| API_PORT | Compose loopback host port, default 8080. |

For a custom client endpoint write only public URLs in `frontend/.env.local` and restart Vite. Spring OAuth login is conditional on a client registration. A Google integration would require the Spring registration client ID and secret, the provider callback URI and trusted redirect origins. No provider credentials are included. Use password login for the local demo.

## Verification

1. Run `./mvnw clean package` under backend. The H2 tests include DTO serialization, state guards, notifications, session replay, socket permissions and a multi-step ride with payment retries.
2. Run `npm ci`, `npm run lint`, `npm run build` and `npm audit` under frontend. Lint and bundling do not execute browser workflows. No frontend unit test script is defined.
3. Visit [health](http://localhost:8080/actuator/health), [cities](http://localhost:8080/api/v1/cities/popular) and, in dev, [Swagger UI](http://localhost:8080/swagger-ui/index.html). Wait for startup seeding. Try the [fare example](API_REFERENCE.md#booking).
4. Use separate browser profiles. Create fictional DRIVER and USER accounts. Choose SEDAN for both. Toggle the driver online. As rider click two distinct points on the map, continue, book and send the request. As driver open Requests, accept and switch to Active Trip. Check that both sides can see messages after reloading.
5. Start and complete the trip, simulate UPI payment and check history. On a second trip try rejection and reselection. Verify the driver returns online after an active cancellation.

## Troubleshooting

- **Blank styles or missing classes** — start Vite from frontend. Reinstall with the lockfile after switching Node versions.
- **401 after reload** — check cookie scope, Secure, browser third-party cookie settings, origin and profile. Sign in again after a dev restart.
- **No driver listed** — check online status, requested vehicle and whether the driver is busy. Reload the list after changing availability.
- **Map search fails** — click the map instead. Search sends the query to Nominatim. Tiles and icons require network access. Avoid real personal locations.
- **No live update** — inspect SockJS negotiation and STOMP connection status. Reload for durable state. Do not copy bearer headers or cookies into reports.
- **Build tests fail in a restricted JVM** — Mockito requires instrumentation. Run with a full JDK allowing the test agent. Do not skip tests to diagnose this.
- **PostgreSQL validation fails** — compare the selected schema and Flyway history. Preserve the database and inspect the failing migration before making changes.
