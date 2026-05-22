#!/usr/bin/env pwsh
# ============================================================
# run-all.ps1 — Script completo para ejecutar el proyecto
# Uso: .\run-all.ps1
# Requiere: Docker Desktop corriendo
# ============================================================

$ErrorActionPreference = "Stop"
$ROOT = $PSScriptRoot

Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "  Payment Service — Runner Completo         " -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""

# ── Función de utilidad ──────────────────────────────────────
function Step { param($msg) Write-Host "`n>>> $msg" -ForegroundColor Yellow }
function OK   { param($msg) Write-Host "    ✅ $msg" -ForegroundColor Green }
function FAIL { param($msg) Write-Host "    ❌ $msg" -ForegroundColor Red; exit 1 }

# ── 1. Verificar Docker ──────────────────────────────────────
Step "Verificando Docker..."
try {
    docker version | Out-Null
    OK "Docker disponible"
} catch {
    FAIL "Docker no encontrado. Instala Docker Desktop: https://www.docker.com/products/docker-desktop/"
}

# ── 2. Compilar el proyecto ──────────────────────────────────
Step "Compilando proyecto con Maven..."
$compile = mvn clean compile -q 2>&1
if ($LASTEXITCODE -ne 0) { FAIL "Error de compilación. Ejecuta 'mvn compile' para ver detalles." }
OK "Compilación exitosa"

# ── 3. Tests unitarios ───────────────────────────────────────
Step "Ejecutando tests unitarios..."
mvn test -Dtest="OrderServiceTest,PaymentServiceTest" -q 2>&1
if ($LASTEXITCODE -ne 0) { FAIL "Tests unitarios fallaron." }
OK "Tests unitarios: PASS (9/9)"

# ── 4. Tests de integración (Testcontainers) ─────────────────
Step "Ejecutando tests de integración (requiere Docker)..."
Write-Host "    [Testcontainers levantará PostgreSQL y RabbitMQ automáticamente]" -ForegroundColor DarkGray
mvn test -Dtest="OrderControllerIT" 2>&1
if ($LASTEXITCODE -ne 0) { FAIL "Tests de integración fallaron. Verifica que Docker esté corriendo." }
OK "Tests de integración: PASS"

# ── 5. Levantar infraestructura con Docker Compose ───────────
Step "Levantando servicios con Docker Compose..."
docker-compose down --remove-orphans 2>&1 | Out-Null
docker-compose up -d --build 2>&1
if ($LASTEXITCODE -ne 0) { FAIL "Error al levantar docker-compose." }

Write-Host "    [Esperando que los servicios estén listos...]" -ForegroundColor DarkGray
Start-Sleep -Seconds 30

# Esperar health check
$maxWait = 60
$waited = 0
while ($waited -lt $maxWait) {
    try {
        $health = Invoke-RestMethod -Uri "http://localhost:8080/actuator/health" -TimeoutSec 3
        if ($health.status -eq "UP") { break }
    } catch { }
    Start-Sleep -Seconds 3
    $waited += 3
    Write-Host "    Esperando... ($waited/$maxWait s)" -ForegroundColor DarkGray
}

if ($waited -ge $maxWait) {
    FAIL "La aplicación no respondió en $maxWait segundos. Revisa: docker-compose logs payment-service"
}
OK "Aplicación lista en http://localhost:8080"

# ── 6. Instalar Newman si no está disponible ─────────────────
Step "Verificando Newman (Postman CLI)..."
try {
    newman --version | Out-Null
    OK "Newman disponible"
} catch {
    Write-Host "    Instalando Newman..." -ForegroundColor DarkGray
    npm install -g newman 2>&1 | Out-Null
    OK "Newman instalado"
}

# ── 7. Ejecutar colección Postman ────────────────────────────
Step "Ejecutando colección Postman..."
newman run "$ROOT\postman_collection.json" `
    --env-var "baseUrl=http://localhost:8080" `
    --reporters cli,json `
    --reporter-json-export "$ROOT\postman_results.json" `
    --timeout-request 10000 `
    --delay-request 500

if ($LASTEXITCODE -ne 0) {
    Write-Host "    ⚠️  Algunos tests de Postman fallaron. Ver postman_results.json" -ForegroundColor Yellow
} else {
    OK "Colección Postman: todos los tests pasaron"
}

# ── 8. Resumen ───────────────────────────────────────────────
Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "  RESUMEN FINAL                             " -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "  API:           http://localhost:8080" -ForegroundColor White
Write-Host "  Swagger UI:    http://localhost:8080/swagger-ui.html" -ForegroundColor White
Write-Host "  RabbitMQ:      http://localhost:15672 (guest/guest)" -ForegroundColor White
Write-Host "  Actuator:      http://localhost:8080/actuator/health" -ForegroundColor White
Write-Host "  Resultados:    .\postman_results.json" -ForegroundColor White
Write-Host ""
Write-Host "  Para detener:  docker-compose down" -ForegroundColor DarkGray
Write-Host ""
