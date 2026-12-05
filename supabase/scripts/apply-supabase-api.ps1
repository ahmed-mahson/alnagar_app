<#
.SYNOPSIS
    يطبّق مخطط Najjarlaw على Supabase عبر Management API (بدون psql).

.DESCRIPTION
    يتطلب Personal Access Token من:
    https://supabase.com/dashboard/account/tokens

.EXAMPLE
    .\apply-supabase-api.ps1 -AccessToken "sbp_xxxxxxxxxxxxxxxxx"
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$AccessToken,

    [string]$ProjectRef = "tkppgneehnkxtbofonhd",

    [string]$MigrationFile = (Join-Path $PSScriptRoot "..\migrations\20261205000000_init.sql")
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $MigrationFile)) {
    Write-Error "ملف المخطط غير موجود: $MigrationFile"
    exit 1
}

$sql = Get-Content -Path $MigrationFile -Raw -Encoding UTF8
$payload = @{ query = $sql } | ConvertTo-Json -Depth 3 -Compress
$headers = @{
    Authorization  = "Bearer $AccessToken"
    "User-Agent"   = "najjarlaw-setup/1.0"
}

Write-Host "تطبيق المخطط على المشروع $ProjectRef ..." -ForegroundColor Cyan

try {
    $response = Invoke-RestMethod `
        -Uri "https://api.supabase.com/v1/projects/$ProjectRef/database/query" `
        -Method Post `
        -Headers $headers `
        -ContentType "application/json" `
        -Body $payload `
        -TimeoutSec 120

    if ($null -ne $response) {
        $response | ConvertTo-Json -Depth 6
    }
    Write-Host "تم تطبيق المخطط بنجاح." -ForegroundColor Green
} catch {
    $status = $_.Exception.Response.StatusCode.value__
    Write-Error "فشل التطبيق (HTTP $status): $($_.ErrorDetails.Message)"
    exit 1
}
