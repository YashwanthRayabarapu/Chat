# Chat Box developer guide

## Repository map

| Path | Purpose |
| --- | --- |
| `.` | Spring Boot API, WebSocket broker, persistence, Flyway migrations, and Java tests (this repository) |
| `../Chat-Box-Frontend/` | Angular single-page application and browser client (sibling repository in this workspace) |
| `docs/chat/architecture.md` | Component design, deployment topology, data model, and message flows |
| `docs/chat/message-delivery-code-walkthrough.md` | Class-by-class trace of a message from composer through storage and recipient delivery |
| `docs/chat/configuration-reference.md` | Profiles and configuration keys with explanations |
| `docker-compose.yaml` | Shared development dependencies for Keycloak/Kafka/Jaeger, not an app deployment |

## Prerequisites

- Java 21 and Maven 3.8+
- Node.js 18+ and npm
- PostgreSQL compatible with the PostgreSQL JDBC driver (the migrations use PostgreSQL features)
- Optional: Kafka when the backend is configured for `app.messaging.mode=kafka`

## Local startup

The backend `local` profile defaults to a PostgreSQL database named `chatdb`, user `chatuser`, password `chatpass`, on `localhost:5432`. Provision that database/user locally or set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to an existing local database. Flyway migrates it automatically at startup.

PowerShell, from `Chat/`:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/chatdb'
$env:DB_USERNAME = 'chatuser'
$env:DB_PASSWORD = 'chatpass'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:4200'
.\mvnw.cmd spring-boot:run
```

If a host timezone name is rejected by PostgreSQL, start the JVM with `-Duser.timezone=UTC`. A packaged run uses `java -Duser.timezone=UTC -jar target\Chat-0.0.1-SNAPSHOT.jar`.

From `Chat-Box-Frontend/`:

```powershell
npm ci
npm run start:dev
```

The local frontend connects to the backend at `http://localhost:8080`; the UI is at `http://localhost:4200`. For production build output, run `npm run build:prod` and serve `dist/angular-training/browser` from a static web server/reverse proxy.

## Useful commands

Run from `Chat/`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

Run from `Chat-Box-Frontend/`:

```powershell
npm run build:dev
npm run build:prod
npm test -- --watch=false --browsers=ChromeHeadless
```

The frontend unit-test command requires a compatible Chrome/Chromium installation. Browser-based end-to-end coverage is not currently configured as a separate automation suite.

## Request and endpoint inventory

Application routes other than registration/login and OpenAPI documentation require authentication. The identity is read from the HTTP-only JWT cookie; user IDs in path parameters are checked against that identity where applicable.

| Method | Route | Purpose |
| --- | --- | --- |
| `POST` | `/auth/register` | Register and establish a session |
| `POST` | `/auth/login` | Authenticate and establish a session |
| `GET` | `/auth/me` | Restore/inspect current session |
| `POST` | `/auth/logout` | Clear the session and mark user offline |
| `GET` | `/users` | Currently returns the authenticated caller a list built from all user records; the normal frontend flow does not call it. Restrict/remove this route before relying on friend-only discovery as an API security boundary. |
| `POST` | `/users/presence` | Set current account presence |
| `GET` | `/users/{currentUserId}/friends` | List current account’s friends |
| `POST` | `/users/{currentUserId}/friends` | Add a friend by phone number |
| `GET` | `/users/{viewerId}/friend/{targetId}` | Fetch an allowed user/friend view |
| `POST` | `/ChatRoom/create/privateChat?friendId={uuid}` | Create/open a private room |
| `POST` | `/ChatRoom/create/group` | Create a group room |
| `GET` | `/ChatRoom/user/{currentUserId}` | List current account’s rooms |
| `GET` | `/ChatRoom/{chatRoomId}` | Fetch room details |
| `GET` | `/ChatRoom/{chatRoomId}/messages?page=0&size=50` | Load paged message history |
| `GET` | `/ChatRoom/{chatRoomId}/messages?afterSeq={n}&size={n}` | Fetch messages after a sequence for recovery/history pagination |
| `POST` | `/ChatRoom/{chatRoomId}/messages` | Save a text message; accepts a client UUID for duplicate protection |
| `GET` | `/notifications/subscribe` | Subscribe to authenticated server-sent notifications |

Swagger UI is served at `/swagger-ui/index.html`; OpenAPI JSON at `/v3/api-docs`.

## WebSocket/STOMP contract

- SockJS handshake endpoint: `/chatBox` (same-origin in production)
- Client publish destination: `/app/chat.send` (supported by the backend; the current chat UI persists messages through the REST send route)
- Room update subscription: `/topic/chatroom.{roomId}`
- Presence subscription: `/topic/presence`
- The handshake and STOMP `CONNECT` authenticate with the same HTTP-only JWT cookie. Do not pass a token in browser local storage or STOMP headers.

## Implementation conventions

- Schema changes belong in a new sequential Flyway migration under `src/main/resources/db/migration`; do not edit migrations already applied to environments.
- Keep authorization checks tied to `AuthContext` and derive sender identity from the authenticated principal. Never trust a client-supplied sender ID.
- Persist messages before broadcasting. Preserve client UUID idempotency and per-room sequence ordering when changing send paths.
- Frontend data access belongs in the API/auth services; components should not duplicate backend transport logic.
- Keep local and production values in their respective Spring profiles and Angular build environments. Secrets belong in deployment secret storage, never source control.

## Known operational constraints

- The backend local mode uses Spring’s in-memory simple broker and does not require Kafka.
- Production defaults select Kafka and the database-backed outbox relay. Kafka, its topic, PostgreSQL, and HTTPS reverse-proxy routing must be provisioned before deploying that profile.
- The repository root Compose stack is not wired as the chat database: its PostgreSQL database is named `keycloak`, and credentials are development-only. It also starts Keycloak, Kafka, AKHQ, and Jaeger. Do not treat it as a production manifest.
- The current root `docker-compose.yaml` uses mutable `latest` tags for several services; pin tested versions and secure credentials before adopting it beyond local experiments.
- `app.kafka.enabled` controls a separate topic-creation configuration. The message publisher/consumer path is activated by `app.messaging.mode=kafka`; these flags are not interchangeable.
- The current outbox writer publishes to Kafka topic `chat.messages`, while the optional `KafkaTopicConfig` creates `chat-room` and reads `chat-room.num-partitions` / `chat-room.replication-factor`, which are not present in the checked-in YAML. Provision/configure `chat.messages` explicitly; do not rely on that optional bean to create the outbox topic without correcting its topic name and property wiring.
