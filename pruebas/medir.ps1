<#
  Corre los casos del plan de pruebas contra el sistema levantado y escribe las tablas de la sección 25.
  Uso, desde la raíz del repositorio y con los 8 contenedores en healthy:
      powershell -ExecutionPolicy Bypass -File pruebas\medir.ps1
  Tarda unos 8 minutos. Los resultados salen de la máquina donde se corre: no se editan a mano.
#>
param([string]$Url = 'http://127.0.0.1:8080/api', [int]$Corridas = 5, [int]$PorCorrida = 200)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)
Add-Type -AssemblyName System.Net.Http
[Net.ServicePointManager]::Expect100Continue = $false
$cliente = New-Object Net.Http.HttpClient
$cliente.Timeout = [TimeSpan]::FromSeconds(15)
$es = [Globalization.CultureInfo]::GetCultureInfo('es-ES')
$salida = 'docs\secciones\resultados'
New-Item -ItemType Directory -Force $salida | Out-Null
$composeNormal = $env:COMPOSE_FILE

function Invoke-Api([string]$Metodo, [string]$Ruta, $Cuerpo, [string]$Token, [string]$Base = $Url) {
    $p = New-Object Net.Http.HttpRequestMessage ([Net.Http.HttpMethod]::new($Metodo)), ($Base + $Ruta)
    if ($Token) { [void]$p.Headers.TryAddWithoutValidation('Authorization', "Bearer $Token") }
    if ($Cuerpo) { $p.Content = New-Object Net.Http.StringContent (($Cuerpo | ConvertTo-Json), [Text.Encoding]::UTF8, 'application/json') }
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    try {
        $r = $cliente.SendAsync($p).GetAwaiter().GetResult()
        $texto = $r.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        $codigo = [int]$r.StatusCode
    } catch { $texto = ''; $codigo = 0 }
    $reloj.Stop()
    $json = $null
    if ($texto) { try { $json = $texto | ConvertFrom-Json } catch {} }
    [pscustomobject]@{ Codigo = $codigo; Ms = $reloj.Elapsed.TotalMilliseconds; Json = $json }
}
function Get-Percentil($Valores, [double]$P) {
    $v = @($Valores | Sort-Object)
    if ($v.Count -eq 0) { return 0 }
    if ($P -eq 50 -and $v.Count % 2 -eq 0) { return ($v[$v.Count / 2 - 1] + $v[$v.Count / 2]) / 2 }
    $v[[Math]::Max(0, [Math]::Ceiling($v.Count * $P / 100) - 1)]
}
function Format-Num([double]$N, [string]$F = '0.0') { $N.ToString($F, $es) }
function Invoke-Compose { $previo = $ErrorActionPreference; $ErrorActionPreference = 'Continue'; docker compose @args 2>&1 | Out-Null; $ErrorActionPreference = $previo }
function Save-Texto([string]$Nombre, [string[]]$Lineas) {
    [IO.File]::WriteAllText((Join-Path (Get-Location) "$salida\$Nombre"), ($Lineas -join "`n") + "`n", (New-Object Text.UTF8Encoding $false))
}
function Wait-Codigo([string]$Ruta, [string]$Token, [int]$Esperado, [int]$Segundos = 120) {
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    while ($reloj.Elapsed.TotalSeconds -lt $Segundos) {
        if ((Invoke-Api GET $Ruta $null $Token).Codigo -eq $Esperado) { return $reloj.Elapsed.TotalSeconds }
        Start-Sleep -Milliseconds 700
    }
    throw "$Ruta no respondió $Esperado en $Segundos s"
}
function New-Sesion {
    $correo = "prueba-$([guid]::NewGuid().ToString('N').Substring(0,10))@ejemplo.com"
    $datos = @{ nombre = 'Ana Torres'; correo = $correo; contrasena = 'clave-de-prueba' }
    $r = Invoke-Api POST '/auth/register' $datos
    if ($r.Codigo -ne 201) { throw "No se pudo crear la cuenta de prueba (código $($r.Codigo)). Revisa que el sistema esté levantado." }
    (Invoke-Api POST '/auth/login' @{ correo = $correo; contrasena = 'clave-de-prueba' }).Json.data.token
}

$inicio = Get-Date
$solicitud = @{ titulo = 'Sistema de reservas de laboratorios'; tutor = 'Ing. Juan Pérez' }

# ---------- Flujos 1, 2 y 3 (P-01 a P-12) ----------
$filas = [ordered]@{}
function Add-Caso($Caso, $Metodo, $Ruta, $Esperado, $R) {
    $k = "$Caso $Metodo $Ruta"
    if (-not $filas.Contains($k)) { $filas[$k] = [pscustomobject]@{ Caso = $Caso; Metodo = $Metodo; Ruta = $Ruta; Esperado = $Esperado; Codigos = @(); Ms = @() } }
    $filas[$k].Codigos += $R.Codigo; $filas[$k].Ms += $R.Ms
}
for ($i = 1; $i -le $Corridas; $i++) {
    Write-Host "Flujos 1 a 3: corrida $i de $Corridas"
    $correo = "prueba-$([guid]::NewGuid().ToString('N').Substring(0,10))@ejemplo.com"
    $cuenta = @{ nombre = 'Ana Torres'; correo = $correo; contrasena = 'clave-de-prueba' }
    Add-Caso 'P-01' POST '/api/auth/register' 201 (Invoke-Api POST '/auth/register' $cuenta)
    Add-Caso 'P-02' POST '/api/auth/register' 409 (Invoke-Api POST '/auth/register' $cuenta)
    $r = Invoke-Api POST '/auth/login' @{ correo = $correo; contrasena = 'clave-de-prueba' }
    $t = $r.Json.data.token
    Add-Caso 'P-03' POST '/api/auth/login' 200 $r
    Add-Caso 'P-04' POST '/api/auth/login' 401 (Invoke-Api POST '/auth/login' @{ correo = $correo; contrasena = 'otra-clave' })
    Add-Caso 'P-05' GET '/api/auth/validate' 200 (Invoke-Api GET '/auth/validate' $null $t)
    Add-Caso 'P-06' GET '/api/resources' 401 (Invoke-Api GET '/resources')
    Add-Caso 'P-07' GET '/api/resources' 401 (Invoke-Api GET '/resources' $null "${t}x")
    Add-Caso 'P-08' GET '/api/resources' 200 (Invoke-Api GET '/resources' $null $t)
    $r = Invoke-Api POST '/resources' $solicitud $t
    $id = $r.Json.data.id
    Add-Caso 'P-09' POST '/api/resources' 201 $r
    Add-Caso 'P-10' PUT '/api/resources/{id}' 200 (Invoke-Api PUT "/resources/$id" @{ titulo = 'Segunda versión' } $t)
    Add-Caso 'P-11' DELETE '/api/resources/{id}' 200 (Invoke-Api DELETE "/resources/$id" $null $t)
    $r = Invoke-Api POST '/resources' $solicitud $t
    $id = $r.Json.data.id
    $reloj = [Diagnostics.Stopwatch]::StartNew(); $codigo = 0
    while ($reloj.Elapsed.TotalSeconds -lt 10) {
        $a = Invoke-Api GET '/notifications' $null $t
        if (@($a.Json.data | Where-Object { $_.solicitudId -eq $id }).Count) { $codigo = 200; break }
        Start-Sleep -Milliseconds 300
    }
    Add-Caso 'P-12' GET '/api/notifications' 200 ([pscustomobject]@{ Codigo = $codigo; Ms = $reloj.Elapsed.TotalMilliseconds })
}
$tex = foreach ($f in $filas.Values) {
    $obtenido = (@($f.Codigos | Select-Object -Unique) -join ', ')
    $ruta = $f.Ruta -replace '\{', '\{' -replace '\}', '\}'
    "$($f.Caso) & \texttt{$ruta} & \texttt{$($f.Metodo)} & $($f.Esperado) & $obtenido & $(Format-Num (Get-Percentil $f.Ms 50)) \\"
}
Save-Texto 'flujos.tex' (@('\newcommand{\FilasFlujos}{%') + ($tex | ForEach-Object { "  $_" }) + '}')

# ---------- Límite de solicitudes (P-13) ----------
Write-Host 'P-13: límite de solicitudes (espera 70 s para que el contador baje)'
Start-Sleep -Seconds 70
$t = New-Sesion
$codigos = 1..120 | ForEach-Object { (Invoke-Api GET '/resources' $null $t).Codigo }
$n429 = @($codigos | Where-Object { $_ -eq 429 }).Count
$n200 = @($codigos | Where-Object { $_ -eq 200 }).Count
Start-Sleep -Seconds 70

# ---------- Servicios caídos (P-15, P-16, P-17 y P-22) ----------
$fallos = @()
$t = New-Sesion
Write-Host 'P-15: resource-service caído'
Invoke-Compose stop resource-service
$r = Invoke-Api GET '/resources' $null $t; $n = Invoke-Api GET '/notifications' $null $t
$fallos += "P-15 & \texttt{resource-\allowbreak service} caído & 503 en menos de 5 s; los avisos siguen & $($r.Codigo) en $(Format-Num ($r.Ms/1000) '0.00') s; avisos $($n.Codigo) \\"
Invoke-Compose start resource-service; [void](Wait-Codigo '/resources' $t 200)

Write-Host 'P-16: notification-service caído'
Invoke-Compose stop notification-service
$r = Invoke-Api POST '/resources' $solicitud $t; $id = $r.Json.data.id
Invoke-Compose start notification-service; [void](Wait-Codigo '/notifications' $t 200)
$reloj = [Diagnostics.Stopwatch]::StartNew(); $llego = 'no llegó en 60 s'
while ($reloj.Elapsed.TotalSeconds -lt 60) {
    $a = Invoke-Api GET '/notifications' $null $t
    if (@($a.Json.data | Where-Object { $_.solicitudId -eq $id }).Count) { $llego = 'llegó al volver'; break }
    Start-Sleep -Seconds 1
}
$fallos += "P-16 & \texttt{notification-\allowbreak service} caído & Se crea la solicitud (201) y el aviso llega después & $($r.Codigo); el aviso $llego \\"

Write-Host 'P-17: base de solicitudes reiniciada'
Invoke-Compose restart bd-solicitudes
$s = Wait-Codigo "/resources/$id" $t 200
$fallos += "P-17 & Base de solicitudes reiniciada & El servicio se recupera solo y los datos siguen & La misma solicitud responde 200 después de $(Format-Num $s) s \\"

Write-Host 'P-22: auth-service caído'
Invoke-Compose stop auth-service
$r = Invoke-Api GET '/resources' $null $t
Invoke-Compose start auth-service
Start-Sleep -Seconds 5
$reloj = [Diagnostics.Stopwatch]::StartNew()
do { Start-Sleep -Seconds 1; $v = Invoke-Api GET '/resources' $null $t } while ($v.Codigo -eq 503 -and $reloj.Elapsed.TotalSeconds -lt 120)
$fallos += "P-22 & \texttt{auth-\allowbreak service} caído & 503 en menos de 5 s; al volver, el token anterior ya no sirve & $($r.Codigo) en $(Format-Num ($r.Ms/1000) '0.00') s; después, $($v.Codigo) con el token anterior \\"
$fallos = @("P-13 & 120 solicitudes seguidas & Unas 19 con 429 & $n200 con 200 y $n429 con 429 \\") + $fallos
Save-Texto 'fallos.tex' (@('\newcommand{\FilasFallos}{%') + ($fallos | ForEach-Object { "  $_" }) + '}')

# ---------- Con y sin gateway (P-14) ----------
Write-Host 'P-14: con y sin gateway'
(Get-Content gateway\nginx.conf -Raw -Encoding UTF8) -replace 'rate=100r/m', 'rate=100000r/m' -replace 'burst=100 ', 'burst=10000 ' |
    ForEach-Object { [IO.File]::WriteAllText((Join-Path (Get-Location) 'pruebas\nginx-medicion.conf'), $_, (New-Object Text.UTF8Encoding $false)) }
$base = 'docker-compose.yml'; if ($composeNormal) { $base = $composeNormal }
try {
    $env:COMPOSE_FILE = "$base;pruebas/medicion.yml"
    Invoke-Compose up -d
    Start-Sleep -Seconds 5
    [void](Wait-Codigo '/salud-inexistente' $null 404)
    $t = New-Sesion
    [void](Wait-Codigo '/resources' $t 200)
    $directo = 'http://127.0.0.1:18002'
    foreach ($x in 1..100) { [void](Invoke-Api GET '/resources' $null $t); [void](Invoke-Api GET '/resources' $null $t $directo) }
    $con = @(); $sin = @(); $filasG = @(); $errores = 0
    for ($i = 1; $i -le $Corridas; $i++) {
        $c = @(); $d = @()
        foreach ($x in 1..$PorCorrida) {
            $r = Invoke-Api GET '/resources' $null $t; if ($r.Codigo -ne 200) { $errores++ }; $c += $r.Ms
            $r = Invoke-Api GET '/resources' $null $t $directo; if ($r.Codigo -ne 200) { $errores++ }; $d += $r.Ms
        }
        $con += $c; $sin += $d
        $filasG += "$i & $(Format-Num (Get-Percentil $c 50)) & $(Format-Num (Get-Percentil $c 95)) & $(Format-Num (Get-Percentil $d 50)) & $(Format-Num (Get-Percentil $d 95)) \\"
    }
} finally {
    $env:COMPOSE_FILE = $composeNormal
    Invoke-Compose up -d
    Remove-Item pruebas\nginx-medicion.conf -ErrorAction SilentlyContinue
}
$filasG += '\midrule'
$filasG += "Todas & $(Format-Num (Get-Percentil $con 50)) & $(Format-Num (Get-Percentil $con 95)) & $(Format-Num (Get-Percentil $sin 50)) & $(Format-Num (Get-Percentil $sin 95)) \\"
Save-Texto 'gateway.tex' (@('\newcommand{\FilasGateway}{%') + ($filasG | ForEach-Object { "  $_" }) + '}')

# ---------- Actualizar un solo servicio ----------
Write-Host 'Actualizar un servicio: cuánto tarda y qué pasa con los demás'
Start-Sleep -Seconds 10
$t = New-Sesion; [void](Wait-Codigo '/resources' $t 200); [void](Wait-Codigo '/notifications' $t 200)
$tiempos = @(); $bien = 0; $total = 0
for ($i = 1; $i -le 3; $i++) {
    $reloj = [Diagnostics.Stopwatch]::StartNew()
    Invoke-Compose up -d --force-recreate --no-deps notification-service
    do {
        $total++; if ((Invoke-Api GET '/resources' $null $t).Codigo -eq 200) { $bien++ }
        Start-Sleep -Milliseconds 800
        $n = Invoke-Api GET '/notifications' $null $t
    } while ($n.Codigo -ne 200 -and $reloj.Elapsed.TotalSeconds -lt 120)
    $tiempos += $reloj.Elapsed.TotalSeconds
    Start-Sleep -Seconds 20
}

$dif = (Get-Percentil $con 50) - (Get-Percentil $sin 50)
Save-Texto 'cifras.tex' @(
    "\newcommand{\MedFecha}{$($inicio.ToString("d 'de' MMMM 'de' yyyy, HH:mm", $es))}"
    "\newcommand{\MedMaquina}{$env:COMPUTERNAME}"
    "\newcommand{\MedCorridas}{$Corridas}"
    "\newcommand{\MedPorCorrida}{$PorCorrida}"
    "\newcommand{\MedGateway}{$(Format-Num $dif)}"
    "\newcommand{\MedErrores}{$errores}"
    "\newcommand{\MedActualizar}{$(Format-Num (Get-Percentil $tiempos 50) '0')}"
    "\newcommand{\MedSiguen}{$bien de $total}"
)
Write-Host ''
Write-Host "Listo. Resultados en $salida"
Write-Host "Con gateway: $(Format-Num (Get-Percentil $con 50)) ms; directo: $(Format-Num (Get-Percentil $sin 50)) ms; errores: $errores"
$malos = @($filas.Values | Where-Object { $e = $_.Esperado; @($_.Codigos | Where-Object { $_ -ne $e }).Count })
if ($malos.Count) { Write-Host 'Casos que no dieron lo esperado:' -ForegroundColor Yellow; $malos | ForEach-Object { Write-Host "  $($_.Caso) $($_.Ruta): $($_.Codigos -join ', ')" } }
