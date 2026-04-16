@echo off
REM ─────────────────────────────────────────────────────────────────────────────
REM Mercury Observer — Setup Script (Windows)
REM ─────────────────────────────────────────────────────────────────────────────

setlocal enabledelayedexpansion
set FAILED=0

echo.
echo Mercury Observer — Setup
echo -----------------------------------------------------------------
echo.
echo Checking prerequisites...
echo.

REM ── Java 21 ──────────────────────────────────────────────────────────────────
where java >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo   [FAIL] Java not found
    echo          Install Java 21: https://adoptium.net/
    set FAILED=1
) else (
    for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
        set JAVA_VER=%%v
        set JAVA_VER=!JAVA_VER:"=!
    )
    echo   [OK]   Java !JAVA_VER! found
)

REM ── Mercury Composable ───────────────────────────────────────────────────────
set MERCURY_DIR=%USERPROFILE%\.m2\repository\org\platformlambda\platform-core
if exist "%MERCURY_DIR%" (
    echo   [OK]   Mercury Composable found in .m2
) else (
    echo   [FAIL] Mercury Composable not found in %USERPROFILE%\.m2\...
    echo          Build Mercury Composable first:
    echo          git clone https://github.com/Accenture/mercury-composable
    echo          cd mercury-composable ^&^& mvn clean install -DskipTests
    set FAILED=1
)

REM ── The JAR ──────────────────────────────────────────────────────────────────
if exist "mercury-observer-portable-1.0.0.jar" (
    echo   [OK]   Found mercury-observer-portable-1.0.0.jar
) else (
    echo   [WARN] mercury-observer-portable-1.0.0.jar not found
    echo          Build it: mvn clean package -DskipTests
)

echo.

REM ── Create observer.properties ───────────────────────────────────────────────
if exist "observer.properties" (
    echo   [OK]   observer.properties already exists
) else (
    echo Creating observer.properties with default settings...
    (
        echo # Mercury Observer Configuration
        echo observer.port=8086
        echo observer.data.dir=./data
        echo observer.dashboard.recent.runs=50
        echo observer.bigquery.enabled=false
        echo observer.bigquery.project.id=
        echo observer.bigquery.dataset=prices
        echo observer.bigquery.table.function.executions=function_executions
        echo observer.bigquery.table.flow.runs=flow_runs
    ) > observer.properties
    echo   [OK]   Created observer.properties
)

REM ── Create data directory ─────────────────────────────────────────────────────
if not exist "data" (
    mkdir data
    echo   [OK]   Created data directory
) else (
    echo   [OK]   Data directory exists
)

echo.
echo -----------------------------------------------------------------

if %FAILED% EQU 1 (
    echo.
    echo Setup incomplete - fix the errors above before starting.
    exit /b 1
) else (
    echo.
    echo All checks passed. Ready to start Mercury Observer.
    echo.
    echo   Edit observer.properties to change port or data directory.
    echo.
    echo   Start the observer:
    echo     start.bat
    echo     -- or --
    echo     java -jar mercury-observer-portable-1.0.0.jar
    echo.
    echo   Open the dashboard:
    echo     http://localhost:8086/dashboard
    echo.
)
endlocal
