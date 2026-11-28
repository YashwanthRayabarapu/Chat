param(
    [string]$Context = 'docker-desktop',
    [string]$DbPassword = 'chatpass',
    [string]$JwtSecret = ''
)

$ErrorActionPreference = 'Stop'

$currentContext = kubectl config current-context
if ($LASTEXITCODE -ne 0 -or $currentContext -ne $Context) {
    throw "Kubernetes context '$Context' is not active. Enable Docker Desktop Kubernetes, then run: kubectl config use-context $Context"
}

if ([string]::IsNullOrWhiteSpace($JwtSecret)) {
    $JwtSecret = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
}
if ($JwtSecret.Length -lt 32) {
    throw 'JWT secret must contain at least 32 characters.'
}

kubectl create namespace chat-box --dry-run=client -o yaml | kubectl apply -f -
if ($LASTEXITCODE -ne 0) { throw 'Could not create the chat-box namespace.' }

kubectl create secret generic chat-secrets --namespace chat-box `
    --from-literal="db-password=$DbPassword" `
    --from-literal="jwt-secret=$JwtSecret" `
    --dry-run=client -o yaml | kubectl apply -f -
if ($LASTEXITCODE -ne 0) { throw 'Could not create the chat-secrets Kubernetes Secret.' }

foreach ($image in @('chat-api:local', 'chat-frontend:local')) {
    docker --context desktop-linux image inspect $image *> $null
    if ($LASTEXITCODE -ne 0) {
        throw "Required local image '$image' is missing. Run .\build-local.ps1 first."
    }
}

kubectl apply -k k8s/local
if ($LASTEXITCODE -ne 0) { throw 'Could not apply the local Kubernetes manifests.' }

& .\load-local-images.ps1 -Images @('chat-api:local', 'chat-frontend:local')
if ($LASTEXITCODE -ne 0) { throw 'Could not load application images into the Kubernetes node.' }

kubectl rollout restart deployment/chat-api deployment/chat-frontend --namespace chat-box
if ($LASTEXITCODE -ne 0) { throw 'Could not restart the application deployments.' }

kubectl rollout status statefulset/chat-postgres --namespace chat-box --timeout=5m
if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL did not become ready.' }
kubectl rollout status deployment/chat-api --namespace chat-box --timeout=5m
if ($LASTEXITCODE -ne 0) { throw 'The Chat API did not become ready.' }
kubectl rollout status deployment/chat-frontend --namespace chat-box --timeout=5m
if ($LASTEXITCODE -ne 0) { throw 'The Chat frontend did not become ready.' }

Write-Host 'Start the local frontend tunnel with: kubectl port-forward --address 127.0.0.1 service/chat-frontend 30080:8080 --namespace chat-box'
Write-Host 'Then open http://127.0.0.1:30080 while the tunnel is running.'
