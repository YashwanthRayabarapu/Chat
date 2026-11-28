# Local Kubernetes deployment

This stack targets the single-node Docker Desktop Kubernetes cluster and uses local-mode messaging (PostgreSQL plus the Spring in-process broker; Kafka is not required). The frontend is served at `http://localhost:30080` and proxies REST, SockJS, and SSE traffic to the API.

From the `Chat` directory in PowerShell:

```powershell
kubectl config use-context docker-desktop
.\build-local.ps1
.\deploy-local.ps1
```

The deploy script creates the `chat-box` namespace and a `chat-secrets` Secret with a local PostgreSQL password and generated JWT signing secret, then applies the manifests. Set `-DbPassword` or `-JwtSecret` to override the local defaults. These credentials are for local development; do not reuse them in a shared or production environment.

CI verification runs on GitHub-hosted runners. Each repository's deploy job targets a Windows self-hosted GitHub Actions runner on the Docker Desktop machine; register such a runner with labels `self-hosted`, `windows`, and `x64`, and ensure Docker Desktop Kubernetes and `kubectl` are available to its service account. The backend workflow applies the stack; the frontend workflow updates the frontend image.
