# Chat backend run configurations

## Local development

Requirements: Java 17+, PostgreSQL, and Maven (the checked-in wrapper can be used).

The default Spring profile is `local`. It uses PostgreSQL at `localhost:5432/chatdb`, the `chatuser` account, local in-process message fanout, and an HTTP auth cookie. Override database values with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` when needed.

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/chatdb'
$env:DB_USERNAME = 'chatuser'
$env:DB_PASSWORD = 'chatpass'
$env:MAVEN_OPTS = "-Duser.home=$env:USERPROFILE -Dmaven.repo.local=$env:USERPROFILE\.m2\repository"
.\mvnw.cmd "-Dspring-boot.run.jvmArguments=-Duser.timezone=UTC" spring-boot:run
```

For a packaged run, build with `.\mvnw.cmd -DskipTests package`, then use `java -jar target\Chat-0.0.1-SNAPSHOT.jar`. If the host timezone is not recognized by PostgreSQL, add `-Duser.timezone=UTC` to the Java command.

On packaged runs, include `-Duser.timezone=UTC` before `-jar` when the host timezone is `Asia/Calcutta` or another ID unsupported by PostgreSQL.

Set `CORS_ALLOWED_ORIGINS=http://localhost:4200` for the local Angular server. The local JWT secret has a development fallback; configure `JWT_SECRET` for any shared environment.

## Production/server

Build and start with the `prod` profile. Supply secrets through the deployment environment or secret manager; do not commit them.

Required: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, and `KAFKA_BOOTSTRAP_SERVERS`. The production profile uses secure cookies and Kafka/outbox delivery by default (`MESSAGING_MODE=kafka`, `OUTBOX_RELAY_ENABLED=true`). Use HTTPS and configure the reverse proxy to forward `/`, `/auth/**`, the remaining API paths, and `/chatBox/**` SockJS/WebSocket traffic to their respective frontend/backend services on the same public origin.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
java -jar target\Chat-0.0.1-SNAPSHOT.jar
```

`CORS_ALLOWED_ORIGINS` is a comma-separated list of complete frontend origins, for example `https://chat.example.com`. Configure TLS at the reverse proxy and forward scheme/host headers.
