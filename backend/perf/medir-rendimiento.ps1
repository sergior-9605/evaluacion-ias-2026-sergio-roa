<#
.SYNOPSIS
    Mide la latencia de los dos endpoints contra la app en ejecución (PostgreSQL con el volumen de seed-volumen)
    y la compara con los objetivos del enunciado §6: consulta p95 < 800 ms y registro p95 < 300 ms.

.DESCRIPTION
    - GET: N consultas a la póliza con más reclamaciones (COP-2024-00011, 11.380) ?page=0&size=20.
    - POST: N registros reales (201) a pólizas individuales distintas creadas por seed-volumen
      (HOG-2025-10000, HOG-2025-10002, ...), con un documento único por ejecución para no caer en el
      camino de duplicado (200), que sería más rápido y falsearía la medición.
    - Antes de medir hace un calentamiento (GET y POST con simular=true, que no guardan) para que el JIT
      y el pool de conexiones no cuenten en los percentiles.
    - Peticiones secuenciales (un cliente). Cada tiempo incluye la descarga completa del cuerpo.
    - Termina con código 0 si se cumplen ambos objetivos y 1 si no.

.EXAMPLE
    ./perf/medir-rendimiento.ps1
    ./perf/medir-rendimiento.ps1 -BaseUrl http://localhost:8080 -GetCount 500 -PostCount 200
#>
param(
    [string]$BaseUrl = 'http://localhost:8080',
    [string]$Policy = 'COP-2024-00011',
    [int]$GetCount = 200,
    [int]$PostCount = 100,
    [int]$WarmUp = 20,
    [double]$GetTargetMs = 800,
    [double]$PostTargetMs = 300
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(15)

function Invoke-Timed([System.Net.Http.HttpRequestMessage]$Request) {
    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    $response = $client.SendAsync($Request).GetAwaiter().GetResult()
    $body = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $watch.Stop()
    $result = [pscustomobject]@{ Ms = $watch.Elapsed.TotalMilliseconds; Status = [int]$response.StatusCode; Body = $body }
    $response.Dispose()
    $Request.Dispose()
    return $result
}

function New-GetRequest {
    New-Object System.Net.Http.HttpRequestMessage([System.Net.Http.HttpMethod]::Get,
        "$BaseUrl/polizas/$Policy/reclamaciones?page=0&size=20")
}

function New-PostRequest([string]$PolicyNumber, [string]$Document, [bool]$Simulate) {
    $url = "$BaseUrl/polizas/$PolicyNumber/reclamaciones"
    if ($Simulate) { $url += '?simular=true' }
    $request = New-Object System.Net.Http.HttpRequestMessage([System.Net.Http.HttpMethod]::Post, $url)
    $request.Headers.Add('X-Asesor-Id', 'perf-script')
    $json = '{"amparo":"INCENDIO","fechaHoraOcurrencia":"2025-12-15T10:00:00-05:00","valorEstimadoPerdida":4500000,' +
            '"descripcion":"Prueba de rendimiento","reportante":{"tipoDocumento":"CC","numeroDocumento":"' + $Document +
            '","nombre":"Reportante de rendimiento","telefono":"3001234567"}}'
    $request.Content = New-Object System.Net.Http.StringContent($json, [System.Text.Encoding]::UTF8, 'application/json')
    return $request
}

# Pólizas individuales de seed-volumen con índice par: HOG-2025-NNNNN, vigentes el 2025-12-15.
function Get-SeedPolicyNumber([int]$Index) { 'HOG-2025-{0:D5}' -f (10000 + 2 * $Index) }

# Percentil por rango más cercano sobre una lista ordenada.
function Get-Percentile([double[]]$Sorted, [double]$Percentile) {
    $rank = [math]::Ceiling($Percentile / 100 * $Sorted.Count)
    return $Sorted[[math]::Max(0, $rank - 1)]
}

function Write-Stats([string]$Name, $Results, [int]$ExpectedStatus, [double]$TargetMs) {
    $unexpected = @($Results | Where-Object { $_.Status -ne $ExpectedStatus })
    $sorted = [double[]]@($Results | ForEach-Object { $_.Ms } | Sort-Object)
    $p50 = Get-Percentile $sorted 50
    $p95 = Get-Percentile $sorted 95
    $max = $sorted[-1]
    $ok = ($p95 -lt $TargetMs) -and ($unexpected.Count -eq 0)
    $verdict = if ($ok) { 'CUMPLE' } else { 'NO CUMPLE' }
    [pscustomobject]@{
        Endpoint       = $Name
        Peticiones     = $Results.Count
        'p50 (ms)'     = [math]::Round($p50, 1)
        'p95 (ms)'     = [math]::Round($p95, 1)
        'max (ms)'     = [math]::Round($max, 1)
        'Objetivo p95' = "< $TargetMs ms"
        'Status != esperado' = $unexpected.Count
        Resultado      = $verdict
    }
    if ($unexpected.Count -gt 0) {
        Write-Warning ("{0}: {1} respuestas con status distinto de {2} (ej.: {3})" -f
            $Name, $unexpected.Count, $ExpectedStatus, (($unexpected | Select-Object -First 3 | ForEach-Object { $_.Status }) -join ', '))
    }
}

# --- Verificaciones previas ---------------------------------------------------------------------------------
try {
    $health = Invoke-Timed (New-Object System.Net.Http.HttpRequestMessage([System.Net.Http.HttpMethod]::Get, "$BaseUrl/actuator/health"))
} catch {
    Write-Error "La app no responde en $BaseUrl. Levante Postgres (docker compose up -d) y la app (./gradlew bootRun)."
    exit 2
}
$probe = Invoke-Timed (New-GetRequest)
if ($probe.Status -ne 200) { Write-Error "GET $Policy respondió $($probe.Status)"; exit 2 }
$total = ($probe.Body | ConvertFrom-Json).reclamaciones.totalElementos
if ($total -lt 11380) {
    Write-Warning "$Policy tiene $total reclamaciones: falta el volumen. Ejecute antes: ./gradlew bootRun --args='--spring.profiles.active=seed-volumen'"
}
Write-Host "App en $BaseUrl - $Policy con $total reclamaciones. Calentando ($WarmUp GET y $WarmUp POST simulados)..."

$runId = Get-Random -Minimum 100000 -Maximum 999999
for ($i = 0; $i -lt $WarmUp; $i++) {
    $null = Invoke-Timed (New-GetRequest)
    $null = Invoke-Timed (New-PostRequest (Get-SeedPolicyNumber $i) ('{0}{1:D4}' -f $runId, $i) $true)
}

# --- Medición -----------------------------------------------------------------------------------------------
Write-Host "Midiendo $GetCount GET y $PostCount POST (secuenciales)..."
$gets = for ($i = 0; $i -lt $GetCount; $i++) { Invoke-Timed (New-GetRequest) }
$posts = for ($i = 0; $i -lt $PostCount; $i++) {
    Invoke-Timed (New-PostRequest (Get-SeedPolicyNumber $i) ('{0}{1:D4}' -f $runId, $i) $false)
}
$client.Dispose()

$rows = @(
    Write-Stats "GET /polizas/$Policy/reclamaciones?page=0&size=20" $gets 200 $GetTargetMs
    Write-Stats 'POST /polizas/{numeroPoliza}/reclamaciones' $posts 201 $PostTargetMs
)
$rows | Format-Table -AutoSize | Out-String -Width 200 | Write-Host

if (@($rows | Where-Object { $_.Resultado -ne 'CUMPLE' }).Count -gt 0) { exit 1 }
exit 0
