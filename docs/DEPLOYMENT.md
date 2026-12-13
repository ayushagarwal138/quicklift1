# Running with PostgreSQL

[Configuration](SETUP_GUIDE.md) · [Database](DATABASE_DESIGN.md) · [Project guide](PROJECT_DOCUMENTATION.md)

## Local Compose stack

Use Docker Compose v2. The Dockerfile copies a prebuilt JAR into a Java 21 runtime and runs it as a non-root account. Build it first. The following commands assume a fresh checkout. If .env already exists, preserve it and use a separate ignored env file with `docker compose --env-file`.

```sh
(cd backend && ./mvnw clean package)
cp -n .env.example .env
```

Set POSTGRES_PASSWORD and JWT_SECRET to different random strings in the ignored file. Use `openssl rand -hex 32` separately for each. Check for exported overrides, especially DB_URL. Start from the repository root.

```sh
docker compose config --quiet
docker compose up -d --build
docker compose ps
curl -fsS http://localhost:8080/actuator/health
docker compose down
```

Wait for API startup before the health check. Run the last command only when finished. The named pgdata volume persists. Changing the environment file does not reset credentials in an initialized cluster. PostgreSQL is internal to Compose. The API binds to loopback. Start the client separately using the [local guide](SETUP_GUIDE.md). Repackage and rebuild after Java changes.

## Separate services

For a managed PostgreSQL instance provision an empty database, configure the JDBC connection with transport protection and set SPRING_PROFILES_ACTIVE=prod, DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET and FLYWAY_BASELINE_ON_MIGRATE=false. Supply credentials through the deployment platform. Run `java -jar backend/target/quicklift-backend-0.0.1-SNAPSHOT.jar`. Use a reviewed migration plan for existing schemas.

Build the web client with both VITE URLs set to the externally reachable HTTPS endpoints. Publish `frontend/dist`. Rewrite browser navigation to index.html, preserving asset, API and SockJS routes. A sample static-host rewrite lives in `frontend/public/_redirects`. Configure proxy WebSocket upgrades and fallback HTTP transports under /ws. Limit allowed origins to trusted client origins and use HTTPS for secure cookies. Prefer a same-site deployment.

## Operational limits

This is a demo deployment recipe. Before opening access to untrusted users, review dependency advisories, cookie request protections, socket lifetimes, logging and permissions. Keep dev tools and API documentation off public hosts. Minimize stored locations and message retention. Test backup restores, readiness, error reporting and rollback with the intended database. Use the previous application image only if the schema is compatible. There is no bundled cloud release pipeline or multi-instance broker.
