@echo off
REM ─────────────────────────────────────────────────────────────────────────────
REM Mercury Observer — Start Script (Windows)
REM ─────────────────────────────────────────────────────────────────────────────

set JAR=mercury-observer-portable-1.0.0.jar

if not exist "%JAR%" (
    echo ERROR: %JAR% not found in current directory.
    echo Build it first: mvn clean package -DskipTests
    exit /b 1
)

if not exist "observer.properties" (
    echo observer.properties not found - running setup first...
    call setup.bat
)

echo Starting Mercury Observer...
echo Dashboard: http://localhost:8086/dashboard
echo Press Ctrl+C to stop.
echo.

java -Xmx256m -jar %JAR%
