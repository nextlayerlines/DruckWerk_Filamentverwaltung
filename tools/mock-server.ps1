# Lokaler Mock des Apps-Script-Backends – nur für Entwicklung/Tests.
#
# Start:
#   powershell -ExecutionPolicy Bypass -File tools/mock-server.ps1
#
# Auf dem Handy:
#   adb reverse tcp:8080 tcp:8080
#   In der App: http://127.0.0.1:8080/exec  /  Secret: testsecret
#
# Der Server hält alles nur im Speicher. Neustart = Ausgangsdaten.

param(
    [int]$Port = 8080,
    [string]$Secret = 'testsecret',
    [switch]$Empty
)

$ErrorActionPreference = 'Stop'

function New-Spool {
    param(
        [string]$Id,
        [string]$Material,
        [string]$Manufacturer,
        [string]$ArticleNumber,
        [string]$Color,
        [string]$ColorHex,
        [int]$NozzleMin,
        [int]$NozzleMax,
        [int]$BedMin,
        [int]$BedMax,
        [double]$Density,
        [int]$SpoolWeight,
        [int]$MeasuredWeight,
        [string]$Location,
        [string]$Shelf,
        [string]$Compartment,
        [string]$Note
    )
    [ordered]@{
        id              = $Id
        material        = $Material
        manufacturer    = $Manufacturer
        articleNumber   = $ArticleNumber
        color           = $Color
        colorHex        = $ColorHex
        nozzleMin       = $NozzleMin
        nozzleMax       = $NozzleMax
        bedMin          = $BedMin
        bedMax          = $BedMax
        density         = $Density
        spoolWeight     = $SpoolWeight
        measuredWeight  = $MeasuredWeight
        remainingWeight = [Math]::Max(0, $MeasuredWeight - $SpoolWeight)
        location        = $Location
        shelf           = $Shelf
        compartment     = $Compartment
        price           = ''
        source          = ''
        note            = $Note
    }
}

$spools = [System.Collections.ArrayList]@()
if (-not $Empty) {
    $spools = [System.Collections.ArrayList]@(
        (New-Spool -Id 'ID0001' -Material 'PLA' -Manufacturer 'BambuLab' -ArticleNumber 'PLA-00001' `
            -Color 'gelb' -ColorHex '#F8DE00' -NozzleMin 180 -NozzleMax 210 -BedMin 50 -BedMax 70 `
            -Density 1.24 -SpoolWeight 130 -MeasuredWeight 360 -Location 'Lager' -Shelf 'A' `
            -Compartment '13' -Note 'Testspule aus dem Mock-Server'),
        (New-Spool -Id 'ID0002' -Material 'PETG' -Manufacturer 'Prusament' -ArticleNumber 'PETG-00002' `
            -Color 'schwarz' -ColorHex '#111111' -NozzleMin 230 -NozzleMax 250 -BedMin 70 -BedMax 85 `
            -Density 1.27 -SpoolWeight 200 -MeasuredWeight 780 -Location 'Lager' -Shelf 'B' `
            -Compartment '04' -Note ''),
        (New-Spool -Id 'ID0003' -Material 'TPU' -Manufacturer 'Extrudr' -ArticleNumber 'TPU-00003' `
            -Color 'rot' -ColorHex '#D32F2F' -NozzleMin 210 -NozzleMax 230 -BedMin 40 -BedMax 60 `
            -Density 1.21 -SpoolWeight 250 -MeasuredWeight 390 -Location 'Regal' -Shelf 'C' `
            -Compartment '01' -Note 'weich')
    )
}

# VIEW-Spalten für "viewConfig"/"setViewConfig". Nur im Speicher, wie alles hier.
$viewColumns = [ordered]@{
    id              = 'Spool ID #'
    material        = 'Material'
    manufacturer    = 'Hersteller'
    color           = 'Farbe'
    remainingWeight = 'Rest (g)'
    location        = 'Ort'
    note            = 'Notizen'
    locked          = 'Gesperrt'
}
$hiddenViewColumns = New-Object 'System.Collections.Generic.HashSet[string]'

function Get-ViewConfigResponse {
    $columns = @()
    foreach ($key in $viewColumns.Keys) {
        $columns += [ordered]@{
            key    = $key
            title  = $viewColumns[$key]
            hidden = $hiddenViewColumns.Contains($key)
        }
    }
    return [ordered]@{
        ok        = $true
        columns   = $columns
        viewReady = $true
        version   = '1.9.0-mock'
    }
}

function Send-Json {
    param($Response, $Object, [int]$StatusCode = 200)
    $json = $Object | ConvertTo-Json -Depth 20 -Compress
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
    $Response.StatusCode = $StatusCode
    $Response.ContentType = 'application/json; charset=utf-8'
    $Response.ContentLength64 = $bytes.Length
    $Response.OutputStream.Write($bytes, 0, $bytes.Length)
    $Response.Close()
    Write-Host ("  -> HTTP {0}" -f $StatusCode)
}

function Convert-FieldValue {
    param([string]$Key, $Value)
    $stringKeys = @(
        'material', 'manufacturer', 'articleNumber', 'color', 'colorHex',
        'location', 'shelf', 'compartment', 'price', 'source', 'note'
    )
    if ($null -eq $Value) {
        if ($Key -in $stringKeys) { return '' }
        return $null
    }
    $text = [string]$Value
    if ($text -eq '') {
        if ($Key -in $stringKeys) { return '' }
        return $null
    }
    if ($Key -in @('nozzleMin', 'nozzleMax', 'bedMin', 'bedMax', 'spoolWeight', 'measuredWeight')) {
        return [int][Math]::Round([double]($text -replace ',', '.'))
    }
    if ($Key -eq 'density') {
        return [double]($text -replace ',', '.')
    }
    return $text
}

function Recompute-Rest {
    param($Spool)
    if ($null -ne $Spool.measuredWeight -and $null -ne $Spool.spoolWeight) {
        $Spool.remainingWeight = [Math]::Max(0, [int]$Spool.measuredWeight - [int]$Spool.spoolWeight)
    } else {
        $Spool.remainingWeight = $null
    }
}

function Find-SpoolIndex {
    param([string]$Id)
    for ($i = 0; $i -lt $spools.Count; $i++) {
        if ([string]$spools[$i].id -ieq $Id) { return $i }
    }
    return -1
}

$listener = [System.Net.HttpListener]::new()
$prefix = "http://127.0.0.1:$Port/"
$listener.Prefixes.Add($prefix)
$listener.Start()

Write-Host "Mock-Backend läuft auf $prefix"
Write-Host "Secret: $Secret"
Write-Host "Auf dem Handy: adb reverse tcp:$Port tcp:$Port"
Write-Host "Endpoint in der App: http://127.0.0.1:$Port/exec"
Write-Host "Beenden mit Ctrl+C"
Write-Host ''

try {
    while ($listener.IsListening) {
        $context = $listener.GetContext()
        $request = $context.Request
        $response = $context.Response

        try {
            $body = ''
            if ($request.HasEntityBody) {
                $reader = [System.IO.StreamReader]::new($request.InputStream, $request.ContentEncoding)
                $body = $reader.ReadToEnd()
                $reader.Close()
            }

            $payload = $null
            if ($body.Trim().Length -gt 0) {
                $payload = $body | ConvertFrom-Json
            }

            $action = if ($payload) { [string]$payload.action } else { [string]$request.QueryString['action'] }
            $requestSecret = if ($payload) { [string]$payload.secret } else { [string]$request.QueryString['secret'] }

            Write-Host ("{0} {1} action={2}" -f $request.HttpMethod, $request.Url.AbsolutePath, $action)

            if ($requestSecret -ne $Secret) {
                Send-Json $response ([ordered]@{ ok = $false; error = 'unauthorized' })
                continue
            }

            switch ($action) {
                'version' {
                    Send-Json $response ([ordered]@{ ok = $true; version = '1.9.0-mock' })
                }
                'list' {
                    Send-Json $response ([ordered]@{ ok = $true; spools = @($spools) })
                }
                'update' {
                    $id = [string]$payload.id
                    $index = Find-SpoolIndex $id
                    if ($index -lt 0) {
                        Send-Json $response ([ordered]@{ ok = $false; error = 'not found' })
                        continue
                    }
                    $target = $spools[$index]
                    if ($payload.fields) {
                        foreach ($property in $payload.fields.PSObject.Properties) {
                            if ($property.Name -in @('id', 'remainingWeight')) { continue }
                            if ($target.Contains($property.Name)) {
                                $target[$property.Name] = Convert-FieldValue $property.Name $property.Value
                            }
                        }
                    }
                    Recompute-Rest $target
                    Send-Json $response ([ordered]@{ ok = $true; id = $id })
                }
                'create' {
                    $id = [string]$payload.id
                    if ([string]::IsNullOrWhiteSpace($id)) {
                        $max = 0
                        foreach ($existing in $spools) {
                            if ($existing.id -match '^ID(\d+)$') {
                                $max = [Math]::Max($max, [int]$Matches[1])
                            }
                        }
                        $id = 'ID' + ($max + 1).ToString('0000')
                    }
                    if ((Find-SpoolIndex $id) -ge 0) {
                        Send-Json $response ([ordered]@{ ok = $false; error = 'id already exists' })
                        continue
                    }
                    $new = [ordered]@{
                        id = $id.ToUpperInvariant(); material = ''; manufacturer = ''; articleNumber = ''
                        color = ''; colorHex = ''; nozzleMin = $null; nozzleMax = $null
                        bedMin = $null; bedMax = $null; density = $null; spoolWeight = $null
                        measuredWeight = $null; remainingWeight = $null; location = ''; shelf = ''
                        compartment = ''; price = ''; source = ''; note = ''
                    }
                    if ($payload.fields) {
                        foreach ($property in $payload.fields.PSObject.Properties) {
                            if ($property.Name -eq 'id') { continue }
                            if ($new.Contains($property.Name)) {
                                $new[$property.Name] = Convert-FieldValue $property.Name $property.Value
                            }
                        }
                    }
                    Recompute-Rest $new
                    [void]$spools.Add($new)
                    Send-Json $response ([ordered]@{ ok = $true; id = $new.id })
                }
                'delete' {
                    $id = [string]$payload.id
                    $index = Find-SpoolIndex $id
                    if ($index -lt 0) {
                        Send-Json $response ([ordered]@{ ok = $false; error = 'not found' })
                        continue
                    }
                    $spools.RemoveAt($index)
                    Send-Json $response ([ordered]@{ ok = $true; id = $id })
                }
                'prepare' {
                    $prepared = ($spools.Count -eq 0)
                    Send-Json $response ([ordered]@{
                        ok = $true
                        prepared = $prepared
                        sheet = 'Mock-Tabelle'
                        message = if ($prepared) { 'prepared' } else { 'already prepared' }
                    })
                }
                'viewConfig' {
                    Send-Json $response (Get-ViewConfigResponse)
                }
                'setViewConfig' {
                    $wanted = @()
                    if ($payload.hidden) { $wanted = @($payload.hidden) }
                    $visible = @($viewColumns.Keys | Where-Object { $_ -notin $wanted })
                    if ($visible.Count -lt 1) {
                        Send-Json $response ([ordered]@{
                            ok = $false
                            error = 'at least one column must stay visible'
                        })
                        continue
                    }
                    $hiddenViewColumns.Clear()
                    foreach ($key in $wanted) {
                        if ($viewColumns.Contains($key)) {
                            [void]$hiddenViewColumns.Add($key)
                        }
                    }
                    Send-Json $response (Get-ViewConfigResponse)
                }
                default {
                    Send-Json $response ([ordered]@{ ok = $false; error = "unknown action: $action" })
                }
            }
        } catch {
            try {
                Send-Json $response ([ordered]@{ ok = $false; error = $_.Exception.Message })
            } catch { }
        }
    }
} finally {
    $listener.Stop()
    $listener.Close()
}
