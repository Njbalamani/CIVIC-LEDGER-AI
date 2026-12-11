<#
.SYNOPSIS
    End-to-end API smoke test for CivicLedger AI.

.DESCRIPTION
    Verifies public access, authentication, role enforcement, analytics, audit read
    access and (optionally) anomaly-detection idempotency. Read-only by default.

.PARAMETER BaseUrl
    Backend or frontend origin, e.g. http://localhost:8080 or http://localhost:3000.
    An /api suffix is added automatically when missing.

.PARAMETER RunDetection
    Also run anomaly detection twice and assert the second run creates no duplicates.

.EXAMPLE
    ./scripts/smoke-test.ps1 -BaseUrl http://localhost:8080

.EXAMPLE
    ./scripts/smoke-test.ps1 -BaseUrl http://localhost:3000 -RunDetection
#>
[CmdletBinding()]
param(
    [string]$BaseUrl = "http://localhost:8080",
    [switch]$RunDetection,
    [string]$Password = "Password123!"
)

$ErrorActionPreference = "Stop"
$script:failures = 0

$api = $BaseUrl.TrimEnd("/")
if ($api -notmatch "/api$") { $api = "$api/api" }

function Pass([string]$message) {
    Write-Host "[PASS] $message" -ForegroundColor Green
}

function Fail([string]$message, [string]$errorText) {
    $script:failures++
    Write-Host "[FAIL] $message - $errorText" -ForegroundColor Red
}

function Check([string]$name, [scriptblock]$action) {
    try {
        & $action
        Pass $name
    } catch {
        Fail $name $_.Exception.Message
    }
}

function Get-Status([scriptblock]$action) {
    try {
        & $action | Out-Null
        return 200
    } catch {
        if ($_.Exception.Response) {
            return [int]$_.Exception.Response.StatusCode
        }
        throw
    }
}

function Login([string]$username) {
    $body = ConvertTo-Json @{ username = $username; password = $Password }
    return Invoke-RestMethod -Method Post -Uri "$api/auth/login" -ContentType "application/json" -Body $body
}

Write-Host "CivicLedger AI smoke test against $api" -ForegroundColor Cyan

Check "Public portal overview is reachable without auth" {
    $overview = Invoke-RestMethod "$api/public/overview"
    if (-not $overview.fiscalYear) { throw "fiscalYear missing from public overview" }
    if (-not $overview.departmentSpending) { throw "departmentSpending missing from public overview" }
}

$badStatus = Get-Status {
    Invoke-RestMethod -Method Post -Uri "$api/auth/login" -ContentType "application/json" `
        -Body (ConvertTo-Json @{ username = "admin"; password = "definitely-wrong" })
}
if ($badStatus -eq 401) { Pass "Wrong password is rejected with 401" } else { Fail "Wrong password rejection" "expected 401, got $badStatus" }

$admin = Login "admin"
Check "Admin login succeeds" {
    if (-not $admin.token) { throw "no token returned" }
    if ($admin.user.role -ne "FINANCE_ADMIN") { throw "unexpected role $($admin.user.role)" }
}

$adminHeaders = @{ Authorization = "Bearer $($admin.token)" }

Check "Authenticated profile returns the admin role" {
    $me = Invoke-RestMethod "$api/auth/me" -Headers $adminHeaders
    if ($me.username -ne "admin") { throw "unexpected username $($me.username)" }
}

Check "Executive analytics loads" {
    $overview = Invoke-RestMethod "$api/analytics/overview" -Headers $adminHeaders
    if ($null -eq $overview.totalBudget) { throw "totalBudget missing" }
}

Check "Model registry is reachable" {
    $models = Invoke-RestMethod "$api/anomalies/models" -Headers $adminHeaders
    if (-not $models -or $models.Count -lt 1) { throw "no models returned" }
}

Check "Audit cases load for an authorised role" {
    $cases = Invoke-RestMethod "$api/audit-cases" -Headers $adminHeaders
    if ($null -eq $cases) { throw "no response body" }
}

$auditor = Login "auditor"
$auditorHeaders = @{ Authorization = "Bearer $($auditor.token)" }
Check "Auditor can read audit cases" {
    $cases = Invoke-RestMethod "$api/audit-cases" -Headers $auditorHeaders
    if ($null -eq $cases) { throw "no response body" }
}

$publicUser = Login "public"
$publicHeaders = @{ Authorization = "Bearer $($publicUser.token)" }
$internalPaths = @("analytics/overview", "anomalies", "budgets", "expenditures", "procurements", "projects", "vendors", "audit-cases")
foreach ($path in $internalPaths) {
    $status = Get-Status { Invoke-RestMethod "$api/$path" -Headers $publicHeaders }
    if ($status -eq 403) {
        Pass "PUBLIC is denied /$path"
    } else {
        Fail "PUBLIC denial /$path" "expected 403, got $status"
    }
}

$unknownStatus = Get-Status { Invoke-RestMethod "$api/this-route-does-not-exist" -Headers $publicHeaders }
if ($unknownStatus -eq 404) { Pass "Unknown API route returns 404" } else { Fail "Unknown route handling" "expected 404, got $unknownStatus" }

if ($RunDetection) {
    Check "Anomaly detection runs as admin" {
        $first = Invoke-RestMethod -Method Post -Uri "$api/anomalies/detect?year=2026" -Headers $adminHeaders
        if ($null -eq $first.created) { throw "created missing from detection result" }
        Write-Host "      first run: created=$($first.created) skipped=$($first.skipped)" -ForegroundColor DarkGray

        $second = Invoke-RestMethod -Method Post -Uri "$api/anomalies/detect?year=2026" -Headers $adminHeaders
        Write-Host "      second run: created=$($second.created) skipped=$($second.skipped)" -ForegroundColor DarkGray
        if ($second.created -ne 0) { throw "detection is not idempotent: second run created $($second.created)" }
    }
}

Write-Host ""
if ($script:failures -gt 0) {
    Write-Host "$($script:failures) smoke check(s) failed" -ForegroundColor Red
    exit 1
}

Write-Host "All smoke checks passed" -ForegroundColor Green
exit 0
