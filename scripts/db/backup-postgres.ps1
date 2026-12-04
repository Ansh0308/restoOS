param(
    [string]$ContainerName = "postgres",
    [string]$DbName = $(if ($env:DB_NAME) { $env:DB_NAME } else { "restoos" }),
    [string]$DbUser = $(if ($env:DB_USERNAME) { $env:DB_USERNAME } else { "restoos" }),
    [string]$OutputDir = "backups"
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupFile = Join-Path $OutputDir "restoos-$DbName-$timestamp.sql"

docker compose exec -T $ContainerName pg_dump -U $DbUser -d $DbName --clean --if-exists --no-owner --no-privileges | Out-File -FilePath $backupFile -Encoding utf8
Write-Host "PostgreSQL backup written to $backupFile"
