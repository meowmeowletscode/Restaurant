$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
if (-not (Test-Path $env:JAVA_HOME)) {
    Write-Error "Set JAVA_HOME to your JDK 21 installation"
    exit 1
}

Set-Location "$PSScriptRoot\backend"

# Load API keys from backend/.env if present
$envFile = Join-Path $PSScriptRoot "backend\.env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
            $name = $matches[1].Trim()
            $value = $matches[2].Trim().Trim('"').Trim("'")
            Set-Item -Path "env:$name" -Value $value
        }
    }
    if ($env:OPENAI_API_KEY) {
        Write-Host "Loaded OPENAI_API_KEY from backend\.env"
    }
} else {
    Write-Host "Tip: copy backend\.env.example to backend\.env and add your OpenAI API key for AI order parsing"
}

$mvn = if (Get-Command mvn -ErrorAction SilentlyContinue) { "mvn" }
       elseif (Test-Path "$env:TEMP\maven\apache-maven-3.9.6\bin\mvn.cmd") { "$env:TEMP\maven\apache-maven-3.9.6\bin\mvn.cmd" }
       else { $null }

if (-not $mvn) {
    Write-Error "Maven not found"
    exit 1
}

& $mvn -q -DskipTests clean package
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -jar target\pos-backend-1.0.0.jar
