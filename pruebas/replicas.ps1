<#
  Levanta tres réplicas de resource-service, hace 60 peticiones y cuenta cuántas atendió cada una.
  Uso, desde la raíz del repositorio y con el sistema levantado:
      powershell -ExecutionPolicy Bypass -File pruebas\replicas.ps1
#>
param([string]$Url = 'http://127.0.0.1:8080/api')
Set-Location (Split-Path $PSScriptRoot)
docker compose up -d --no-recreate --scale resource-service=3
Write-Host 'Esperando a que las tres réplicas estén listas...'
do { Start-Sleep -Seconds 3; $sanas = @(docker compose ps resource-service --format '{{.Health}}' | Where-Object { $_ -eq 'healthy' }).Count } while ($sanas -lt 3)
Start-Sleep -Seconds 6

$correo = "prueba-$([guid]::NewGuid().ToString('N').Substring(0,10))@ejemplo.com"
$cuenta = @{ nombre = 'Ana Torres'; correo = $correo; contrasena = 'clave-de-prueba' } | ConvertTo-Json
Invoke-RestMethod "$Url/auth/register" -Method Post -ContentType 'application/json' -Body $cuenta | Out-Null
$token = (Invoke-RestMethod "$Url/auth/login" -Method Post -ContentType 'application/json' -Body $cuenta).data.token

$desde = [DateTime]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ssZ')
1..60 | ForEach-Object { Invoke-RestMethod "$Url/resources" -Headers @{ Authorization = "Bearer $token" } | Out-Null }
Start-Sleep -Seconds 1
Write-Host 'Peticiones que atendió cada réplica:'
docker compose logs gateway --no-log-prefix --since $desde | Where-Object { $_ -match '\| /api/resources \|' } |
    ForEach-Object { ($_ -split '\|')[-1].Trim() } | Group-Object | Format-Table Name, Count -AutoSize

Write-Host 'Vuelvo a dejar una sola réplica'
docker compose up -d --no-recreate --scale resource-service=1
