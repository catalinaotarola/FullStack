# iniciar-servicios.ps1 — Abre una ventana de PowerShell por cada microservicio de GasExpress (Windows).
# Qué hace: lanza los 5 servicios en el orden recomendado: seguridad (8081), usuarios (8082), productos (8083), ventas (8084)
# y gateway (8080). Antes hay que compilar UNA vez:  .\mvnw.cmd -DskipTests package   (desde esta carpeta "backend").
# Uso:  .\iniciar-servicios.ps1
$ErrorActionPreference = 'Stop'
$carpeta = $PSScriptRoot
foreach ($s in @('seguridad', 'usuarios', 'productos', 'ventas', 'gateway')) {
    $jar = Join-Path $carpeta "$s\target\$s-1.0.0.jar"
    if (-not (Test-Path $jar)) { Write-Host "Falta $jar. Ejecuta primero: .\mvnw.cmd -DskipTests package" -ForegroundColor Red; exit 1 }
    Start-Process powershell -ArgumentList '-NoExit', '-Command', "`$host.UI.RawUI.WindowTitle='$s'; Set-Location '$carpeta'; java -jar '$jar'"
    Start-Sleep -Seconds 2
}
Write-Host 'Servicios iniciando. Espera ~30 s y abre http://localhost:8080/swagger-ui.html' -ForegroundColor Green
