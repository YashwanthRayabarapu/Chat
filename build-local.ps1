$ErrorActionPreference = 'Stop'

docker --context desktop-linux build --pull --tag chat-api:local .
if ($LASTEXITCODE -ne 0) { throw 'Chat API image build failed.' }

docker --context desktop-linux build --pull --tag chat-frontend:local ..\Chat-Box-Frontend
if ($LASTEXITCODE -ne 0) { throw 'Chat frontend image build failed.' }

Write-Host 'Built chat-api:local and chat-frontend:local for Docker Desktop Kubernetes.'
