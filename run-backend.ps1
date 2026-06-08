$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
if (-not (Test-Path $env:JAVA_HOME)) {
    Write-Error "Set JAVA_HOME to your JDK 21 installation"
    exit 1
}
Set-Location "$PSScriptRoot\backend"
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    mvn spring-boot:run
} else {
    $mvn = "$env:TEMP\maven\apache-maven-3.9.6\bin\mvn.cmd"
    if (-not (Test-Path $mvn)) {
        Write-Host "Maven not found. Install Maven or download to $env:TEMP\maven"
        exit 1
    }
    & $mvn spring-boot:run
}
