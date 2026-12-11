<#
.SYNOPSIS
    Runs the backend, AI and frontend verification suites for CivicLedger AI.

.DESCRIPTION
    Backend tests run through Docker Maven (no local Maven required), AI tests use the
    local ai-service virtual environment when present, and the frontend runs a production
    build (TypeScript project build plus Vite).

.EXAMPLE
    ./scripts/run-tests.ps1

.EXAMPLE
    ./scripts/run-tests.ps1 -SkipFrontend
#>
[CmdletBinding()]
param(
    [switch]$SkipBackend,
    [switch]$SkipAi,
    [switch]$SkipFrontend
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$script:failures = 0

function Invoke-Step([string]$name, [scriptblock]$action) {
    Write-Host ""
    Write-Host "== $name ==" -ForegroundColor Cyan
    & $action
    if ($LASTEXITCODE -ne 0) {
        $script:failures++
        Write-Host "$name failed with exit code $LASTEXITCODE" -ForegroundColor Red
    } else {
        Write-Host "$name passed" -ForegroundColor Green
    }
}

if (-not $SkipBackend) {
    Invoke-Step "Backend unit tests (Docker Maven)" {
        docker run --rm -v "${root}/backend:/workspace" -v civicledger_m2:/root/.m2 `
            -w /workspace maven:3.9-eclipse-temurin-21 mvn -B test
    }
}

if (-not $SkipAi) {
    Invoke-Step "AI service tests (pytest)" {
        Push-Location "$root/ai-service"
        try {
            $python = Join-Path $PWD ".venv\Scripts\python.exe"
            if (-not (Test-Path -LiteralPath $python)) { $python = "python" }
            & $python -m pytest -q
        } finally {
            Pop-Location
        }
    }
}

if (-not $SkipFrontend) {
    Invoke-Step "Frontend typecheck and production build" {
        Push-Location "$root/frontend"
        try {
            if (-not (Test-Path -LiteralPath "node_modules")) {
                & npm.cmd install --no-audit --no-fund
                if ($LASTEXITCODE -ne 0) { return }
            }
            & npm.cmd run build
        } finally {
            Pop-Location
        }
    }
}

Write-Host ""
if ($script:failures -gt 0) {
    Write-Host "$($script:failures) suite(s) failed" -ForegroundColor Red
    exit 1
}

Write-Host "All requested suites passed" -ForegroundColor Green
exit 0
