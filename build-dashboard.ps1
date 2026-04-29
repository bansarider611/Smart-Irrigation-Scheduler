$javaHome = 'C:\Program Files\BellSoft\LibericaJDK-25-Full'
$projectRoot = $PSScriptRoot
$mysqlJar = Join-Path $projectRoot 'lib\mysql-connector-j-9.6.0.jar'
$classesDir = Join-Path $projectRoot 'build\classes'
New-Item -ItemType Directory -Force -Path $classesDir | Out-Null
$sources = Get-ChildItem -Path (Join-Path $projectRoot 'src') -Filter '*.java' |
    ForEach-Object { $_.FullName }
& "$javaHome\bin\javac.exe" --module-path "$javaHome\jmods;$mysqlJar" --add-modules javafx.controls,java.net.http,mysql.connector.j -d $classesDir $sources
if ($LASTEXITCODE -eq 0) {
    Write-Host 'Build successful.'
}
