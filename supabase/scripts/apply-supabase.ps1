<#
.SYNOPSIS
    يطبّق مخطط قاعدة بيانات Najjarlaw على مشروع Supabase.

.DESCRIPTION
    يشغّل ملف migration عبر psql باستخدام رابط اتصال PostgreSQL.
    احصل على الرابط من: Supabase Dashboard -> Project Settings -> Database.

.EXAMPLE
    .\apply-supabase.ps1 -DatabaseUrl "postgresql://postgres:PASSWORD@db.tkppgneehnkxtbofonhd.supabase.co:5432/postgres"

.EXAMPLE
    .\apply-supabase.ps1 -DatabaseUrl "postgresql://postgres.tkppgneehnkxtbofonhd:PASSWORD@aws-0-eu-central-1.pooler.supabase.com:5432/postgres" -MigrationFile "..\migrations\20261205000000_init.sql"
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$DatabaseUrl,

    [string]$MigrationFile = (Join-Path $PSScriptRoot "..\migrations\20261205000000_init.sql")
)

$ErrorActionPreference = "Stop"

if (-not (Get-Command psql -ErrorAction SilentlyContinue)) {
    Write-Error @"
لم يتم العثور على psql في PATH.

البديل الأسهل: افتح Supabase Dashboard -> SQL Editor،
والصق محتوى الملف:
  $MigrationFile
ثم اضغط Run.

أو ثبّت PostgreSQL client:
  winget install PostgreSQL.PostgreSQL.17
"@
    exit 1
}

$resolved = Resolve-Path $MigrationFile -ErrorAction SilentlyContinue
if (-not $resolved) {
    Write-Error "ملف المخطط غير موجود: $MigrationFile"
    exit 1
}

Write-Host "تطبيق المخطط:" -ForegroundColor Cyan
Write-Host "  $resolved" -ForegroundColor Gray
Write-Host "على قاعدة البيانات:" -ForegroundColor Cyan
Write-Host "  $($DatabaseUrl -replace ':[^:@/]+@', ':***@')" -ForegroundColor Gray

& psql $DatabaseUrl -v ON_ERROR_STOP=1 -f $resolved
if ($LASTEXITCODE -ne 0) {
    Write-Error "فشل تطبيق المخطط (exit code $LASTEXITCODE)."
    exit $LASTEXITCODE
}

Write-Host "تم تطبيق المخطط بنجاح." -ForegroundColor Green
Write-Host "تحقق من الجداول:" -ForegroundColor Cyan
Write-Host "  select table_name from information_schema.tables where table_schema = 'public' order by table_name;" -ForegroundColor Gray
