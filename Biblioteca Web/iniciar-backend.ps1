# Ejecutar desde PowerShell. Las contraseñas se solicitan de forma oculta.
$databaseUrl = (Read-Host 'URL JDBC [Enter = jdbc:postgresql://localhost:5432/biblioteca]').Trim()
if ([string]::IsNullOrWhiteSpace($databaseUrl)) {
 $databaseUrl = 'jdbc:postgresql://localhost:5432/biblioteca'
}
if ($databaseUrl -notmatch '^jdbc:postgresql://[^/\s:]+(:[0-9]+)?/[^\s?]+(\?[^\s]*)?$') {
 throw 'URL incorrecta. Usa el formato jdbc:postgresql://localhost:5432/biblioteca y vuelve a ejecutar el script.'
}
$databaseUser = (Read-Host 'Usuario PostgreSQL [Enter = biblioteca]').Trim()
if ([string]::IsNullOrWhiteSpace($databaseUser)) { $databaseUser = 'biblioteca' }
$dbSecret = Read-Host 'Contraseña PostgreSQL' -AsSecureString
if ($dbSecret.Length -eq 0) { throw 'La contraseña PostgreSQL no puede estar vacía.' }
$initialSecret = Read-Host 'Contraseña inicial para bibliotecario (12 caracteres minimo; Enter para no crearlo)' -AsSecureString
if ($initialSecret.Length -gt 0 -and $initialSecret.Length -lt 12) {
 throw 'La contraseña inicial necesita al menos 12 caracteres. Vuelve a ejecutar el script.'
}
$env:BIBLIOTECA_DB_URL = $databaseUrl
$env:BIBLIOTECA_DB_USER = $databaseUser
$env:BIBLIOTECA_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $dbSecret).Password
$env:BIBLIOTECA_INITIAL_PASSWORD = [System.Net.NetworkCredential]::new('', $initialSecret).Password
Write-Host "Conectando a $databaseUrl como $databaseUser"
Push-Location (Join-Path $PSScriptRoot 'backend')
try {
 mvn spring-boot:run
} finally {
 Pop-Location
 Remove-Item Env:BIBLIOTECA_DB_PASSWORD -ErrorAction SilentlyContinue
 Remove-Item Env:BIBLIOTECA_INITIAL_PASSWORD -ErrorAction SilentlyContinue
}
