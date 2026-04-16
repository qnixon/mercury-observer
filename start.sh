#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# Mercury Observer — Start Script
# ─────────────────────────────────────────────────────────────────────────────

JAR="target/mercury-observer-portable-1.0.0.jar"

if [ ! -f "target/mercury-observer-portable-1.0.0.jar" ]; then
    echo "ERROR: $JAR not found in current directory."
    echo "Build it first: mvn clean package -DskipTests"
    exit 1
fi

if [ ! -f "observer.properties" ]; then
    echo "observer.properties not found — running setup first..."
    chmod +x setup.sh && ./setup.sh
fi

PORT=$(grep "observer.port" observer.properties 2>/dev/null \
    | sed 's/observer.port=//' | tr -d ' ' || echo "8086")

echo "Starting Mercury Observer on port ${PORT:-8086}..."
echo "Dashboard: http://localhost:${PORT:-8086}/dashboard"
echo "Press Ctrl+C to stop."
echo ""

java -Xmx256m -jar "$JAR"
