# Chat Box configuration reference

This document describes the settings currently present in the backend Spring YAML and frontend Angular environments. Keep secrets and environment-specific values outside version control. Spring environment variables override YAML placeholders; command-line Spring properties can override both.

## Backend profiles

`src/main/resources/application.yaml` is the common configuration and sets the default profile to `local`. `application-local.yaml` supplies local database defaults and local message fanout. `application-prod.yaml` requires deployment-provided database, Kafka, JWT, and CORS values and enables Kafka/outbox behavior by default. Activate production with `SPRING_PROFILES_ACTIVE=prod`.

| Variable | Used by | Required when | Meaning |
| --- | --- | --- | --- |
| `DB_URL` | Spring datasource | Prod; optional locally if defaults are accepted | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/chatdb` |
| `DB_USERNAME` | Spring datasource | Prod; optional locally | PostgreSQL service account |
| `DB_PASSWORD` | Spring datasource | Prod; optional locally | PostgreSQL credential; inject via secret manager |
| `JWT_SECRET` | `app.auth.jwt-secret` | All shared/prod environments | Signing secret. Auth service requires at least 32 UTF-8 bytes. Local profile has a development-only fallback. |
| `CORS_ALLOWED_ORIGINS` | MVC CORS and WebSocket allowed origins | Prod; local defaults to `http://localhost:4200` | Comma-separated exact frontend origins, including scheme and port where relevant |
| `KAFKA_BOOTSTRAP_SERVERS` | Custom Kafka producer/consumer | Kafka messaging mode | Comma-separated broker endpoints; local profile defaults to `localhost:9092` |
| `MESSAGING_MODE` | Prod profile placeholder | Optional; defaults to `kafka` in prod | `local` enables after-commit local fanout; `kafka` enables outbox and Kafka consumers/producers |
| `OUTBOX_RELAY_ENABLED` | Prod profile placeholder | Optional; defaults to `true` in prod | Enables scheduled outbox publisher when messaging mode is `kafka` |
| `HOSTNAME` | Kafka consumer group, outbox node ID | Optional | Node identifier; set uniquely per backend instance for per-node Kafka consumer groups |

### Local profile example

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/chatdb'
$env:DB_USERNAME = 'chatuser'
$env:DB_PASSWORD = 'chatpass'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:4200'
```

### Production profile example

```text
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:postgresql://db-host:5432/chatdb
DB_USERNAME=<secret reference>
DB_PASSWORD=<secret reference>
JWT_SECRET=<at least 32 random UTF-8 bytes>
CORS_ALLOWED_ORIGINS=https://chat.example.com
KAFKA_BOOTSTRAP_SERVERS=kafka-1:9092,kafka-2:9092
```

Do not use those placeholder values literally. Store credentials in your orchestrator/secret manager, restrict network access, enable TLS/authentication for database and Kafka as appropriate, and keep TLS termination and proxy forwarding aligned.

## `application.yaml` properties

| Property | Why it exists / effective behavior |
| --- | --- |
| `spring.profiles.default: local` | Uses local profile automatically unless another profile is explicitly active. |
| `spring.application.name: Chat` | Service identity for logs/monitoring integrations. |
| `spring.hikari.leak-detection-threshold: 20000` | Intended to log a warning when a JDBC connection is held longer than 20 seconds. It appears nested at `spring.hikari`; Spring Boot normally binds this under `spring.datasource.hikari`, so verify/fix this key if leak detection is expected to be active. |
| `spring.datasource.*` | PostgreSQL JDBC driver and credentials. Base file uses required placeholders; the local profile provides local defaults. |
| `spring.jackson.serialization.write-dates-as-timestamps: false` | Serializes date/time values as readable JSON strings. |
| `spring.jpa.hibernate.ddl-auto: validate` | Hibernate checks entity/schema alignment; Flyway owns schema changes. It will not create/update schema. |
| `spring.jpa.show-sql: false` | Avoids printing every SQL statement to normal logs. |
| `spring.jpa.properties.hibernate.format_sql: true` | Formats Hibernate SQL if emitted by logging/configuration. |
| `spring.jpa.properties.hibernate.jdbc.batch_size: 50` | Batches eligible Hibernate JDBC operations. |
| `spring.jpa.properties.hibernate.jdbc.timeout: 30` | JDBC query timeout hint in seconds as consumed by Hibernate/driver. |
| `spring.jpa.database-platform` | Selects the PostgreSQL Hibernate dialect. |
| `spring.flyway.enabled/locations` | Runs versioned scripts from `classpath:db/migration` on startup. |
| `spring.flyway.baseline-on-migrate: true`, `baseline-version: 0` | Supports baselining an existing schema; understand current schema state before introducing a database to a new deployment. |
| `spring.autoconfigure.exclude: KafkaAutoConfiguration` | Disables Spring Boot’s automatic Kafka setup; this project supplies conditional producer/consumer configuration classes when mode is `kafka`. Do not assume the `spring.kafka.producer/consumer` subsection configures those custom factories. |
| `spring.kafka.bootstrap-servers` | Broker address consumed directly by the custom Kafka configurations. |
| `spring.kafka.producer.*`, `consumer.*`, `listener.*` | Declares framework-style Kafka settings; some settings are superseded/unused by the explicit custom factory code. Producer idempotence/acks/retries and consumer group/offset/ack behavior are set in `KafkaProducerConfig` and `KafkaConsumerConfig`. Verify changes against those classes. |
| `server.forward-headers-strategy: framework` (local profile) | Allows Spring to interpret forwarded host/scheme headers from a trusted proxy. In deployment, configure the proxy to overwrite/forward these headers safely; this setting alone does not make an untrusted proxy safe. |
| `websocket.endpoint`, `websocket.broker.*` | Descriptive values for endpoint/prefixes; the active endpoint and prefixes are configured as literals in `WebSocketConfig` (`/chatBox`, `/app`, `/topic`, `/queue`). Editing these YAML keys alone does not change the runtime endpoint. |
| `notifications.sse.enabled`, `timeout` | Declares SSE-related settings; current notification service/controller wiring should be checked before assuming these values control emitter lifecycle. |
| `app.cors.allowed-origins` | Shared allowlist consumed by MVC CORS and STOMP endpoint origin checks. |
| `app.media.upload-dir`, `max-size`, `allowed-types` | Media limits/intended upload configuration; current chat UI and upload endpoint support may be incomplete. `max-size` is read by `ImageService`; allowed type and upload directory are not broadly wired in the inspected controller surface. |
| `app.images.path` | Filesystem path injected into `ImageService`; base value `disk-C` is a placeholder and should be replaced before using image operations. |
| `app.messaging.mode` | `local` selects the after-commit event listener; `kafka` selects outbox persistence, Kafka consumers, and relay path. |
| `app.kafka.consumer-group` | Kafka consumer group identifier. Defaults to a node-specific name. Each application node uses its own group for broadcast-to-each-node semantics. |
| `app.kafka.consumer-concurrency` | Number of Kafka consumer threads per backend node. |
| `app.kafka.topic.partitions`, `replication-factor` | Intended topic sizing metadata; explicit topic creation currently reads `chat-room.num-partitions` and `chat-room.replication-factor` instead, and only activates with `app.kafka.enabled=true`. Those `chat-room.*` keys are absent from the checked-in YAML. In addition, `KafkaTopicConfig` creates `chat-room`, while outbox events publish to `chat.messages`. Provision `chat.messages` explicitly and correct the topic-creation wiring before relying on automatic topic creation. |
| `app.outbox.relay-enabled` | Turns on scheduled publishing only in Kafka mode. Local profile disables it; prod defaults it on. |
| `app.outbox.poll-interval-ms` | Delay between relay poll cycles. |
| `app.outbox.batch-size` | Max pending outbox rows claimed per relay batch. |
| `app.outbox.max-attempts` | Maximum publish attempts before the relay stops claiming an event. |
| `app.outbox.publish-timeout-seconds` | Wait bound for Kafka publish acknowledgements. |
| `app.outbox.claim-timeout-seconds` | Time after which a claimed event lock is treated as stale. |
| `app.outbox.leader-lock-seconds` | Lease duration for the database-backed singleton outbox relay lock. |
| `app.outbox.node-id` | Relay lock owner identifier; default uses host name. |
| `app.outbox.retention-days` | Retention period for cleanup of published outbox rows. |
| `app.outbox.cleanup-cron` | Cron expression for cleanup schedule; default is 03:00 server time. |
| `app.auth.jwt-secret` | JWT signing key. Never use local fallback in shared/prod deployments. |
| `app.auth.jwt-expiration-minutes` | JWT validity duration (default 720 minutes). |
| `app.auth.cookie-name` | Cookie key shared by REST authentication and WebSocket handshake. |
| `app.auth.cookie-max-age-seconds` | Browser cookie lifetime; default 43,200 seconds. Keep aligned with token lifetime. |
| `app.auth.cookie-secure` | Adds the Secure cookie flag. Must be true for HTTPS production. |

### Profile-specific behavior

| Setting | Local | Production default |
| --- | --- | --- |
| Database | `localhost:5432/chatdb`, `chatuser` / `chatpass` | Required environment values |
| Messaging | `local` in-process fanout | `kafka` |
| Outbox relay | Off | On |
| JWT secret | Development fallback (replace for shared use) | Required `JWT_SECRET` |
| Secure cookie | Off for local HTTP | On; requires HTTPS |
| CORS origin | `http://localhost:4200` | Required explicit origin list |

## Frontend environment configuration

Files in the sibling frontend project: `../Chat-Box-Frontend/src/app/environments/environment.ts` and `environment.prod.ts`. Angular’s production build replaces the development file during compilation. Environment values are bundled into public JavaScript; **never place secrets or privileged credentials here**.

| Frontend key | Development | Production | Purpose |
| --- | --- | --- | --- |
| `production` | `false` | `true` | Framework/build behavior; gates dev-only auth helper. |
| `apiUrl` | `http://localhost:8080` | Current page origin | REST base URL. Production expects reverse-proxied same-origin API routes. |
| `wsUrl` | `http://localhost:8080/chatBox` | Current page origin + `/chatBox` | SockJS endpoint; production uses HTTPS page origin. |
| `devAutoLogin` | `false` | `false` | Optional localhost-only dev helper; disabled in checked-in config. |
| `devUser.email/password` | Sample placeholders | Empty | Used only if dev auto-login is manually enabled; do not put real credentials in source. |

Commands: `npm run start:dev` serves development config; `npm run build:prod` compiles production config. The `start:prod` script serves the production Angular configuration locally and is not a replacement for deploying the generated static assets.

## Repository Compose file

Root `docker-compose.yaml` currently configures PostgreSQL for **Keycloak** (`keycloak` database/user), Keycloak at `8180`, Kafka at `9092`, AKHQ at `8085`, and Jaeger at `16686` / OTLP ports. It does not define the Chat API, frontend, or the `chatdb` database expected by the backend local profile. Those values do not automatically configure the chat service. The credentials and `latest` tags are for development only.
