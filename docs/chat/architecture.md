# Chat Box architecture and design

## System context

```mermaid
flowchart LR
    User[Browser user]
    UI[Angular 17 SPA]
    API[Spring Boot REST API]
    WS[STOMP / SockJS endpoint\nSpring simple broker]
    DB[(PostgreSQL)]
    Outbox[(Transactional outbox)]
    Kafka[(Kafka, production messaging mode)]

    User --> UI
    UI -->|REST over HTTP(S), cookie credentials| API
    UI <-->|SockJS / STOMP, authenticated cookie| WS
    API --> DB
    API -->|local mode: after-commit event| WS
    API -->|kafka mode: message + outbox in DB transaction| DB
    DB --> Outbox
    Outbox -->|relay| Kafka
    Kafka -->|per-node consumer group| WS
    WS -->|room and presence topics| UI
```

The Angular application is a browser client, not an independent messaging server. REST handles authentication, account/friend/room operations, and message persistence/history. STOMP/SockJS carries live room and presence updates. The backend persists a message before it is broadcast. The current chat composer sends through `POST /ChatRoom/{roomId}/messages`; the frontend also subscribes to the room topic for live updates, including the sender’s broadcast. Client UUID and sequence-based upsert behavior prevent the REST response and topic echo from rendering twice.

## Logical components

| Component | Responsibilities |
| --- | --- |
| Angular app | Registration/login UI, cookie-based session restoration, sidebar, friend/group selection, history and text composer, STOMP subscriptions |
| Auth/security layer | BCrypt password hashes, JWT validation from HTTP-only cookie, authenticated principal, same-user access checks, CORS and login/register rate limiting |
| REST controllers/services | Validate requests, authorize room membership, manage friends/rooms/presence, persist message history |
| WebSocket/STOMP | Authenticate handshake and `CONNECT`, accept configured client messages, publish to room/presence topics |
| PostgreSQL | Durable users, friendships, rooms, membership, message history, visibility/status fields, sequence counters, and outbox |
| Kafka (optional by mode) | Cross-node message event fanout through a transactional outbox and one consumer group per application node |

`WebConfig` configures MVC CORS and the login/register rate-limit interceptor. `WebSocketConfig` separately configures the STOMP endpoint, broker destinations, WebSocket origin allowlist, and inbound STOMP authentication. These classes configure different transports.

## Main data model

```mermaid
erDiagram
    USERS ||--o{ FRIENDS : "user / friend"
    USERS ||--o{ CHAT_ROOM_USERS : joins
    CHAT_ROOMS ||--o{ CHAT_ROOM_USERS : contains
    CHAT_ROOMS ||--o{ MESSAGES : stores
    USERS ||--o{ MESSAGES : sends
    MESSAGES ||--o{ MESSAGE_STATUS : tracks
    USERS ||--o{ MESSAGE_STATUS : receives
    MESSAGES ||--o{ MESSAGE_USER_VISIBILITY : hides
    USERS ||--o{ MESSAGE_USER_VISIBILITY : owns
    CHAT_ROOMS ||--o{ OUTBOX_EVENTS : emits
```

Key tables are created/evolved by migrations V1–V8: `users`, `friends`, `chat_rooms`, `chat_room_users`, `messages`, `message_status`, `message_user_visibility`, `user_privacy_settings`, `blocked_users`, `outbox_events`, and `outbox_relay_lock`. Messages have a client request UUID and per-room sequence used for idempotency and ordered history recovery. PostgreSQL JSONB stores message metadata/outbox payloads.

## Data flows

### Session restore

1. Registration/login validates credentials and returns a JWT in an HTTP-only cookie; the token is not returned in the response body.
2. On app initialization, Angular calls `GET /auth/me` with credentials.
3. The backend validates the cookie and returns the current user. The route guard waits for this result before allowing the protected chat route.
4. The client establishes the authenticated SockJS/STOMP connection and reports online presence.

### Private/group message

```mermaid
sequenceDiagram
    participant B as Sender browser
    participant A as Chat API
    participant D as PostgreSQL
    participant E as Fanout path
    participant R as Recipient browser

    B->>A: POST room messages (cookie, content, UUID)
    A->>A: Validate session and room membership
    A->>D: Commit message and room sequence; outbox row in Kafka mode
    D-->>A: Commit
    A-->>B: Saved message response
    A->>E: Publish after commit (local event or Kafka outbox relay)
    E-->>R: STOMP room topic event
    R->>A: GET history / afterSeq when opening or catching up
    A->>D: Read ordered persisted history
    D-->>R: Messages
```

In local mode, after-commit application events feed the in-process simple broker. This serves a single backend instance. In Kafka mode, an outbox row is written in the same database transaction as the message; a relay publishes it, and each backend node consumes using its own consumer group before broadcasting to its local WebSocket sessions. History comes from PostgreSQL, so a disconnected browser can catch up after reconnecting.

### Presence

An authenticated STOMP connection triggers a credentialed REST presence update. Disconnect/logout sets the user offline. The server publishes presence to `/topic/presence`; an abrupt browser/network exit may be detected asynchronously.

## Infrastructure and deployment topology

### Local development

```mermaid
flowchart LR
    Browser[Browser] -->|HTTP :4200| FE[Angular dev server]
    FE -->|REST + SockJS :8080| API[Spring Boot API]
    API --> DB[(PostgreSQL :5432)]
```

The backend defaults to the `local` profile and local broker mode. PostgreSQL is mandatory. Kafka is not needed for the default local profile. Keep browser/backend origins aligned with CORS and the Angular environment file.

### Production shape

```mermaid
flowchart LR
    Client[Browser]
    Proxy[HTTPS reverse proxy / static hosting]
    FE[Angular static assets]
    API1[Chat API node]
    API2[Chat API node]
    DB[(Managed PostgreSQL)]
    K[(Kafka cluster)]
    Client -->|HTTPS, same origin| Proxy
    Proxy --> FE
    Proxy -->|/auth, REST, /chatBox SockJS/WebSocket| API1
    Proxy -->|load-balanced requests and upgraded socket| API2
    API1 --> DB
    API2 --> DB
    API1 --> K
    API2 --> K
```

The production profile defaults to Kafka/outbox mode and secure cookies. Deploy over HTTPS, route `/chatBox/**` with WebSocket upgrade and SockJS fallback support, preserve forwarded scheme/host headers, configure every public frontend origin, and use a stable JWT secret. Database migrations run at application startup; deployment should grant the service account only the required migration/runtime permissions. The simple broker is process-local, so multi-node fanout depends on the Kafka path.

The root `docker-compose.yaml` is a general development stack, not this production topology: it defines a `keycloak` database, Keycloak, Kafka, AKHQ, and Jaeger, but no Chat API or Angular service and no `chatdb`/`chatuser` database. Its sample passwords and mutable image tags are not production-grade.

## Security boundaries

- Credentials are sent over HTTPS in production; JWT is kept in an HTTP-only cookie and is not readable by frontend JavaScript.
- Spring Security protects non-public REST routes. The authenticated identity comes from the cookie-derived principal; path IDs are checked against that identity.
- STOMP handshake and `CONNECT` are authenticated. Message sender identity is derived server-side, not trusted from the JSON body.
- CORS and WebSocket origin patterns must be explicit and limited to the deployed UI origins.
- Current CSRF configuration disables Spring CSRF; cookie SameSite=Lax offers a browser safeguard but does not replace a deliberate CSRF strategy for all deployment topologies. Review this before exposing cross-site deployments.

## Delivery semantics and limits

The database is the source of truth for chat history. REST send responses and WebSocket room events can both represent the same message, so the client deduplicates by UUID/sequence. Kafka/outbox mode is designed for durable asynchronous cross-node fanout; the local simple broker is not a durable queue. Although status-related tables exist, the current UI does not expose verified recipient delivery/read acknowledgements.
