# Optional. Pass the thumbprint of an already trusted local TLS inspection root.
param([Parameter(Mandatory)][ValidatePattern('^[A-Fa-f0-9]{40}$')][string]$Thumbprint)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$cert = Get-Item -LiteralPath "Cert:\LocalMachine\Root\$Thumbprint"
$override = Join-Path $root 'docker-compose.override.yml'
if (Test-Path -LiteralPath $override) { throw "Compose override already exists." }
[IO.File]::WriteAllBytes((Join-Path $root '.build-ca.cer'), $cert.RawData)
$lines = @('services:')
foreach ($service in 'user-service','event-service','booking-service','api-gateway') {
    $lines += @("  ${service}:", '    build:', '      secrets: [build_ca]')
}
$lines += @('secrets:', '  build_ca:', '    file: ./.build-ca.cer')
Set-Content -LiteralPath $override -Value $lines -Encoding ascii
