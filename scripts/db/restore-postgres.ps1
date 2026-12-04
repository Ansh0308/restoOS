param(
    [Parameter(Mandatory = $true)][string]$BackupFile,
    [string]$ContainerName = "postgres",
    [string]$DbName = $(if ($env:DB_NAME) { $env:DB_NAME } else { "restoos" }),
    [string]$DbUser = $(if ($env:DB_USERNAME) { $env:DB_USERNAME } else { "restoos" })
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path $BackupFile)) {
    throw "Backup file not found: $BackupFile"
}

Get-Content -Raw $BackupFile | docker compose exec -T $ContainerName psql -v ON_ERROR_STOP=1 -U $DbUser -d $DbName
Write-Host "PostgreSQL restore completed from $BackupFile into $DbName"
