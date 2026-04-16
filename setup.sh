#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# Mercury Observer — Setup Script
# Checks prerequisites and creates observer.properties if it doesn't exist.
# ─────────────────────────────────────────────────────────────────────────────

set -e

GREEN='\033[0;32m'
AMBER='\033[0;33m'
RED='\033[0;31m'
NC='\033[0m'

ok()   { echo -e "${GREEN}  ✓${NC} $1"; }
warn() { echo -e "${AMBER}  !${NC} $1"; }
fail() { echo -e "${RED}  ✗${NC} $1"; FAILED=1; }

FAILED=0

echo ""
echo "Mercury Observer — Setup"
echo "─────────────────────────────────────────────────────────────────"
echo ""
echo "Checking prerequisites..."
echo ""

# ── Java 21 ──────────────────────────────────────────────────────────────────
if command -v java &> /dev/null; then
    JAVA_VER=$(java -version 2>&1 | head -1 | grep -oP '(?<=version ")[^"]+' || true)
    JAVA_MAJOR=$(echo "$JAVA_VER" | cut -d'.' -f1)
    if [ "$JAVA_MAJOR" -ge 21 ] 2>/dev/null; then
        ok "Java $JAVA_VER found"
    else
        fail "Java 21+ required, found Java $JAVA_VER"
        echo "     Install Java 21: https://adoptium.net/"
    fi
else
    fail "Java not found"
    echo "     Install Java 21: https://adoptium.net/"
fi

# ── Mercury Composable libraries ─────────────────────────────────────────────
MERCURY_DIR="$HOME/.m2/repository/org/platformlambda/platform-core"
if [ -d "$MERCURY_DIR" ]; then
    MERCURY_VER=$(ls "$MERCURY_DIR" | grep -v maven-metadata | sort -V | tail -1)
    ok "Mercury Composable $MERCURY_VER found in .m2"

    # Auto-patch pom.xml to use the installed Mercury version
    if [ -f "pom.xml" ] && [ -n "$MERCURY_VER" ]; then
        CURRENT_VER=$(grep -oP '(?<=<mercury.version>)[^<]+' pom.xml || true)
        if [ "$CURRENT_VER" != "$MERCURY_VER" ]; then
            sed -i "s|<mercury.version>.*</mercury.version>|<mercury.version>${MERCURY_VER}</mercury.version>|" pom.xml
            ok "Updated pom.xml: mercury.version $CURRENT_VER → $MERCURY_VER"
        else
            ok "pom.xml mercury.version already matches ($MERCURY_VER)"
        fi
    fi
else
    fail "Mercury Composable not found in ~/.m2/repository/org/platformlambda/"
    echo "     Build Mercury Composable first:"
    echo "     git clone https://github.com/Accenture/mercury-composable"
    echo "     cd mercury-composable && mvn clean install -DskipTests"
fi

# ── The JAR itself ────────────────────────────────────────────────────────────
if [ -f "target/mercury-observer-portable-1.0.0.jar" ]; then
    ok "Found target/mercury-observer-portable-1.0.0.jar"
else
    warn "JAR not built yet"
    echo "     Build it first: mvn clean package -DskipTests"
fi

echo ""

# ── Create observer.properties if missing ────────────────────────────────────
if [ -f "observer.properties" ]; then
    ok "observer.properties already exists — skipping creation"
else
    echo "Creating observer.properties with default settings..."
    cat > observer.properties << 'PROPS'
# ── Mercury Observer Configuration ───────────────────────────────────────────
# Edit these settings before starting the observer.
# ─────────────────────────────────────────────────────────────────────────────

# Port the observer listens on (default: 8086)
observer.port=8086

# Directory where CSV files are written (default: ./data)
observer.data.dir=./data

# Number of recent flow runs shown in the dashboard (default: 50)
observer.dashboard.recent.runs=50

# ── BigQuery (optional — leave disabled for local/desktop use) ───────────────
observer.bigquery.enabled=false
observer.bigquery.project.id=
observer.bigquery.dataset=prices
observer.bigquery.table.function.executions=function_executions
observer.bigquery.table.flow.runs=flow_runs
PROPS
    ok "Created observer.properties"
fi

# ── Create data directory ─────────────────────────────────────────────────────
DATA_DIR=$(grep "observer.data.dir" observer.properties 2>/dev/null \
    | sed 's/observer.data.dir=//' | tr -d ' ' || echo "./data")
DATA_DIR="${DATA_DIR:-./data}"

if [ -d "$DATA_DIR" ]; then
    ok "Data directory exists: $DATA_DIR"
else
    mkdir -p "$DATA_DIR"
    ok "Created data directory: $DATA_DIR"
fi

echo ""
echo "─────────────────────────────────────────────────────────────────"

if [ "$FAILED" -eq 1 ]; then
    echo ""
    echo -e "${RED}Setup incomplete — fix the errors above before starting.${NC}"
    exit 1
else
    echo ""
    echo -e "${GREEN}All checks passed. Ready to start Mercury Observer.${NC}"
    echo ""
    echo "  Edit observer.properties to change port or data directory."
    echo ""
    echo "  Build and start:"
    echo "    mvn clean package -DskipTests"
    echo "    ./start.sh"
    echo ""
    PORT=$(grep "observer.port" observer.properties 2>/dev/null \
        | sed 's/observer.port=//' | tr -d ' ' || echo "8086")
    echo "  Open the dashboard:"
    echo "    http://localhost:${PORT:-8086}/dashboard"
    echo ""
fi
