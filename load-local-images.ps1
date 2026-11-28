param(
    [string[]]$Images = @('chat-api:local', 'chat-frontend:local')
)

$ErrorActionPreference = 'Stop'

$nodeName = kubectl get nodes -o jsonpath='{.items[0].metadata.name}'
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($nodeName)) {
    throw 'Could not identify the Docker Desktop Kubernetes node.'
}

foreach ($image in $Images) {
    docker --context desktop-linux image inspect $image *> $null
    if ($LASTEXITCODE -ne 0) {
        throw "Local image '$image' is missing. Build it before loading the cluster."
    }

    docker --context desktop-linux save $image |
        docker --context desktop-linux exec -i $nodeName ctr --namespace=k8s.io images import --all-platforms --digests --snapshotter=overlayfs -
    if ($LASTEXITCODE -ne 0) { throw "Could not stream image '$image' into containerd." }

    Write-Host "Loaded $image into Kubernetes node $nodeName."
}
