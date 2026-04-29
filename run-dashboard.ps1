$javaHome = 'C:\Program Files\BellSoft\LibericaJDK-25-Full'
$projectRoot = $PSScriptRoot
$mysqlJar = Join-Path $projectRoot 'lib\mysql-connector-j-9.6.0.jar'
$classesDir = Join-Path $projectRoot 'build\classes'
& "$javaHome\bin\java.exe" --enable-native-access=javafx.graphics --module-path "$javaHome\jmods;$mysqlJar" --add-modules javafx.controls,java.net.http,mysql.connector.j -cp $classesDir SmartIrrigationGUI
