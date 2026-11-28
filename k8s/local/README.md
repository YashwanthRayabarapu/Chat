# Local Kubernetes deployment

This stack targets the single-node Docker Desktop Kubernetes cluster and uses local-mode messaging (PostgreSQL plus the Spring in-process broker; Kafka is not required). The frontend proxies REST, SockJS, and SSE traffic to the API. Docker Desktop does not publish this cluster's NodePort to Windows, so use `kubectl port-forward` to reach it locally.

From the `Chat` directory in PowerShell:

```powershell
kubectl config use-context docker-desktop
.\build-local.ps1
.\deploy-local.ps1
kubectl port-forward --address 127.0.0.1 service/chat-frontend 30080:8080 --namespace chat-box
```

Open `http://127.0.0.1:30080` while the port-forward command is running. Stop the forwarding process with Ctrl+C; the Kubernetes workloads remain running.

The deploy script creates the `chat-box` namespace and a `chat-secrets` Secret with a local PostgreSQL password and generated JWT signing secret, then applies the manifests. Set `-DbPassword` or `-JwtSecret` to override the local defaults. These credentials are for local development; do not reuse them in a shared or production environment.

CI verification runs on GitHub-hosted runners. Each repository's deploy job targets a Windows self-hosted GitHub Actions runner on the Docker Desktop machine; register such a runner with labels `self-hosted`, `windows`, and `x64`, and ensure Docker Desktop Kubernetes and `kubectl` are available to its service account. The backend workflow applies the stack; the frontend workflow updates the frontend image.
