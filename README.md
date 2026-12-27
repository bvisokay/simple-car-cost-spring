# Simple Car Cost

Compare vehicle prices by what each remaining month of use would cost. Users keep a list of cars, and each one shows
its price, miles, time left and **cost per remaining month (CPRM)**:

```
months left = (useful miles - current miles) / (annual miles / 12)
CPRM        = price / months left
```

This is a rewrite of the Next.js and MongoDB version, using Spring Boot, React and PostgreSQL.

## Start it

You need Docker. From a clean checkout:

```sh
docker compose up --build
```

Open <http://localhost:8080> and register. Stop with `Ctrl+C`. `docker compose down -v` also deletes the data.

No configuration is needed. To change ports, copy `.env.example` to `.env`.

## Architecture

```
Browser ── Nginx ─┬─ /                    React build (static files)
                  ├─ /api/v1/insights/*   insights-service ── "insights" schema
                  └─ /api/v1/*            cost-service ────── "cost" schema
                                               │                  ▲
                                               └── Kafka (optional activity log)
```

| Folder | Contents |
|---|---|
| `backend/cost-service` | Accounts, sign-in, settings, cars, import, estimates |
| `backend/insights-service` | Activity log. **New:** the Next.js app had nothing like it. |
| `frontend` | React, TypeScript, Vite |
| `deploy` | [Production install, update and rollback](deploy/README.md) |
| `docs/aws.md` | Hosting options on AWS |
| `JAVA_VERSIONS.md` | What changes on Java 21 and 17 |

**Validation limits** are all in
[`Limits.java`](backend/cost-service/src/main/java/com/simplecarcost/cost/Limits.java). Request validation uses those
constants and the frontend loads them from `GET /api/v1/limits`, so a limit is changed in that one file.

**Sign-in.** `cost-service` issues a signed JWT in an `HttpOnly` cookie that lasts 24 hours. `insights-service` checks it
with the public key from `/.well-known/jwks.json` and never sees passwords. The token cannot be revoked early: a copied
cookie works until it expires, even after logout or a password change. Replacing the signing key signs everyone out.
Requests that change data also need the `X-XSRF-TOKEN` header, with the value of the `XSRF-TOKEN` cookie.

**Errors** are RFC 9457 problem details. Validation errors add an `errors` list of `field` and `message`.

**Database.** One PostgreSQL database with a schema and login role per service. Neither role can read the other's schema.
Flyway creates and updates the tables when a service starts.

### Kafka

Kafka carries only the activity log shown at `/insights`. The app works fully without it: set `ACTIVITY_ENABLED=false`.

- `cost-service` sends one JSON message to the topic `activity.v1` after an action, keyed by user id:
  ```json
  {"id": "uuid", "userId": "uuid", "type": "CAR_ADDED", "detail": "2020 Jeep Wrangler", "occurredAt": "2026-12-27T14:39:47Z"}
  ```
  Types: `REGISTERED`, `SIGNED_IN`, `PASSWORD_CHANGED`, `SETTINGS_UPDATED`, `CAR_ADDED`, `CAR_UPDATED`, `CAR_REMOVED`.
- `insights-service` stores each message under its `id`, so a repeated message changes nothing.
- Sending is best effort. If Kafka is down, the user's request still succeeds and that log entry is lost. Anything that
  must not lose events would need a transactional outbox, which this deliberately leaves out.
- Entries are kept forever; there is no cleanup job.

## Development

Install **JDK 25** and **Node 24**. Maven is not needed: `./mvnw` downloads the right version. Docker is still needed for
the database, Kafka and the tests.

```sh
docker compose up -d db kafka                              # PostgreSQL on 5433, Kafka on 9094
cd backend && ./mvnw -DskipTests package                   # once, and after changing Java code
java -jar cost-service/target/cost-service.jar             # port 8081
java -jar insights-service/target/insights-service.jar     # port 8082, in a second terminal
cd frontend && npm ci && npm run dev                       # http://localhost:5173, in a third terminal
```

You can also run `CostServiceApplication` and `InsightsServiceApplication` from an IDE.
API docs are at <http://localhost:8081/swagger-ui.html> and <http://localhost:8082/swagger-ui.html>. They are off in production.

### Tests

| Command | What it covers |
|---|---|
| `cd backend && ./mvnw verify` | Unit tests, and API tests with real PostgreSQL and Kafka containers (Testcontainers) |
| `cd frontend && npm run lint && npm test` | Lint and component tests |
| `cd frontend && npx playwright install --with-deps chromium && npm run e2e` | Browser test. Start the full stack first. |

To run the browser test without installing a browser, use the Playwright image:

```sh
cd frontend && docker run --rm --network container:simple-car-cost-web-1 -e BASE_URL=http://localhost \
  -v "$PWD":/work -w /work mcr.microsoft.com/playwright:v1.66.1-noble npx playwright test
```

## Troubleshooting

| Problem | Cause and fix |
|---|---|
| `port is already allocated` | Set `WEB_PORT` or `DB_PORT` in `.env`. Kafka's port 9094 is fixed in `compose.yaml`. |
| 502 right after starting | The Java services need about 10 seconds. Check `docker compose logs cost-service`. |
| `password authentication failed` | Database passwords apply only when the volume is created. Restore the old ones, or run `docker compose down -v`, which deletes the data. |
| Signed out after a restart | Without `JWT_PRIVATE_KEY_PATH`, development uses a new key on each start. Sign in again. |
| Every change returns 403 | The CSRF token is missing. Reload the page. API clients must send the `X-XSRF-TOKEN` header. |
| Signed out right after signing in, in production | The cookie is `Secure`, so the site must use HTTPS. |
| Activity page stays empty | Check `docker compose logs kafka insights-service`, and that `ACTIVITY_ENABLED` is the same for both services. |
| Vite warns that 5173 is in use on a wildcard address | Harmless if nothing else runs there. Seen under WSL. Vite still serves `localhost:5173`. |
| Testcontainers finds no Docker | Start Docker, and check that your user can run `docker ps`. |
| A container stops with exit code 137 | Out of memory. The full stack uses about 1 GB; try `ACTIVITY_ENABLED=false` and `docker compose stop kafka`. |
