# Run in a fresh PowerShell process from the repository root with the app ports free.
$ErrorActionPreference = 'Stop'
$project = 'campusqa' + [guid]::NewGuid().ToString('N')
$env:CAMPUS_QA = 'isolated'
$env:QA_BASE_URL = 'http://127.0.0.1:8080'
$env:QA_UI = 'http://localhost:3000'
$env:CORS_ALLOWED_ORIGIN = $env:QA_UI
$env:POSTGRES_USER = 'campusmesh'
$env:POSTGRES_PASSWORD = [guid]::NewGuid().ToString('N')
$env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
$env:QA_PASSWORD = [guid]::NewGuid().ToString('N')
$env:APP_BOOTSTRAP_ADMIN_ENABLED = 'true'
$env:APP_BOOTSTRAP_ADMIN_USERNAME = 'qamanager'
$env:APP_BOOTSTRAP_ADMIN_FULL_NAME = 'QA Manager'
$env:APP_BOOTSTRAP_ADMIN_PASSWORD = $env:QA_PASSWORD

function Invoke-QACompose {
    docker compose -p $project -f docker-compose.yml -f scripts/qa-images.yml @args
    if ($LASTEXITCODE) { throw "Compose failure in $project" }
}

try {
    Invoke-QACompose up -d --no-build --wait --wait-timeout 360
    node scripts/qa.mjs
    if ($LASTEXITCODE) { throw 'API checks failed' }
    node frontend/e2e.mjs
    if ($LASTEXITCODE) { throw 'Chrome checks failed' }
    $keys = Invoke-QACompose exec -T redis redis-cli --scan --pattern 'campusmesh:v2:resources*'
    if (!$keys) { throw 'Resource cache empty' }
    Write-Output 'PASS Redis resource cache'
    $sql = "select count(*)>0 and bool_and(o.sent_at is not null and p.event_id is not null) from booking_outbox o left join processed_events p using(event_id) where o.payload::jsonb->>'eventType'='NOTIFICATION_CREATED'"
    for ($i=0; $i -lt 40; $i++) {
        $result = Invoke-QACompose exec -T postgres psql -U campusmesh -d campusmesh -Atc $sql
        if ($result -eq 't') { break }
        Start-Sleep -Seconds 3
    }
    if ($result -ne 't') { throw 'Kafka delivery unconfirmed' }
    Write-Output 'PASS Kafka notification publication and consumption'
} finally {
    # Only the randomly named disposable project owns these volumes.
    Invoke-QACompose down --volumes
}
