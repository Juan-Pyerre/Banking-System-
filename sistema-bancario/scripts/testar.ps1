# Compila o projeto e roda todos os testes JUnit sem Maven (usa os .jar do cache ~/.m2).
# Uso:  powershell -ExecutionPolicy Bypass -File scripts\testar.ps1           (compila + testa)
#       powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -SoCompilar
#       powershell -ExecutionPolicy Bypass -File scripts\testar.ps1 -Abrir    (compila e abre o programa)
#       -Saida build\back   pasta de compilação própria (cada agente usa a sua para não apagar a do outro);
#                           com -Abrir e -Saida, o banco de dados também fica nessa pasta (não mexe em dados/)
#       -Classe gui.mobile.Demo  roda outra classe com main (ex.: gerador de capturas) em vez de app.Main
#       -Pacote servico     roda só os testes de um pacote
param([switch]$SoCompilar, [switch]$Abrir, [string]$Saida = 'build\teste', [string]$Classe = 'app.Main', [string]$Pacote = '')
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot)

$jdk = if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) { "$env:JAVA_HOME\bin" } else {
    Split-Path (Get-ChildItem "$env:ProgramFiles\Java" -Recurse -Filter javac.exe | Select-Object -First 1).FullName }
$m2 = Join-Path $env:USERPROFILE '.m2\repository'
$libs = @(
    'com\h2database\h2\2.2.224\h2-2.2.224.jar',
    'org\junit\jupiter\junit-jupiter-api\5.10.2\junit-jupiter-api-5.10.2.jar',
    'org\junit\jupiter\junit-jupiter-engine\5.10.2\junit-jupiter-engine-5.10.2.jar',
    'org\junit\jupiter\junit-jupiter-params\5.10.2\junit-jupiter-params-5.10.2.jar',
    'org\junit\platform\junit-platform-commons\1.10.2\junit-platform-commons-1.10.2.jar',
    'org\junit\platform\junit-platform-engine\1.10.2\junit-platform-engine-1.10.2.jar',
    'org\junit\platform\junit-platform-launcher\1.10.2\junit-platform-launcher-1.10.2.jar',
    'org\opentest4j\opentest4j\1.3.0\opentest4j-1.3.0.jar',
    'org\apiguardian\apiguardian-api\1.1.2\apiguardian-api-1.1.2.jar'
) | ForEach-Object { Join-Path $m2 $_ }
$faltando = $libs | Where-Object { -not (Test-Path $_) }
if ($faltando) { Write-Host "Faltam bibliotecas no cache .m2:`n$($faltando -join "`n")" -ForegroundColor Red; exit 1 }
$cp = $libs -join ';'

$saida = $Saida
if (Test-Path $saida) { Remove-Item $saida -Recurse -Force }
New-Item "$saida\main", "$saida\test" -ItemType Directory -Force | Out-Null

Get-ChildItem src\main\java -Recurse -Filter *.java | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' } | Set-Content "$saida\main.txt" -Encoding ascii
& "$jdk\javac.exe" -encoding UTF-8 -Xlint:none -d "$saida\main" -cp $cp "@$saida\main.txt"
if ($LASTEXITCODE -ne 0) { Write-Host "ERRO DE COMPILACAO (main)" -ForegroundColor Red; exit 1 }
Copy-Item src\main\resources\* "$saida\main" -Recurse -Force
Write-Host "Compilacao OK" -ForegroundColor Green
if ($Abrir) {
    $props = @("-Dfile.encoding=UTF-8")
    if ($Saida -ne 'build\teste') { $props += "-Dbanco.url=jdbc:h2:./$($saida -replace '\\','/')/banco" }
    $cpAbrir = "$saida\main;$cp"
    if (Test-Path "$saida\test") { $cpAbrir = "$saida\test;$cpAbrir" }
    & "$jdk\java.exe" @props -cp $cpAbrir $Classe; exit $LASTEXITCODE
}
if ($SoCompilar) { exit 0 }

$fontesTeste = @(Get-ChildItem src\test\java -Recurse -Filter *.java) + @(Get-Item scripts\RodarTestes.java)
$fontesTeste | ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' } | Set-Content "$saida\test.txt" -Encoding ascii
& "$jdk\javac.exe" -encoding UTF-8 -Xlint:none -d "$saida\test" -cp "$saida\main;$cp" "@$saida\test.txt"
if ($LASTEXITCODE -ne 0) { Write-Host "ERRO DE COMPILACAO (testes)" -ForegroundColor Red; exit 1 }
& "$jdk\java.exe" "-Djava.awt.headless=false" "-Dfile.encoding=UTF-8" -cp "$saida\test;$saida\main;$cp" RodarTestes $Pacote
exit $LASTEXITCODE

