#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# build-all.sh — Build all three Mercury Composable test apps
# Run from the mercury-test-apps/ directory
# ─────────────────────────────────────────────────────────────────────────────

set -e

APPS=("echo-service" "random-counter" "health-poller")

# Auto-detect installed Mercury Composable version
MERCURY_DIR="$HOME/.m2/repository/org/platformlambda/platform-core"
if [ -d "$MERCURY_DIR" ]; then
    MERCURY_VER=$(ls "$MERCURY_DIR" | grep -v maven-metadata | sort -V | tail -1)
    echo "==> Detected Mercury Composable $MERCURY_VER"
else
    echo "ERROR: Mercury Composable not found in ~/.m2"
    echo "       Build it first: git clone https://github.com/Accenture/mercury-composable"
    echo "       cd mercury-composable && mvn clean install -DskipTests"
    exit 1
fi

for app in "${APPS[@]}"; do
    echo ""
    echo "==> Building $app..."
    cd "$app"

    # Patch Mercury version in pom.xml
    CURRENT_VER=$(grep -oP '(?<=<mercury.version>)[^<]+' pom.xml || true)
    if [ "$CURRENT_VER" != "$MERCURY_VER" ]; then
        sed -i "s|<mercury.version>.*</mercury.version>|<mercury.version>${MERCURY_VER}</mercury.version>|" pom.xml
        echo "    Updated mercury.version: $CURRENT_VER → $MERCURY_VER"
    fi

    # Fix AppConfigReader package if needed (Mercury 4.4.4+)
    find src -name "*.java" -exec sed -i \
        's/org\.platformlambda\.core\.system\.AppConfigReader/org.platformlambda.core.util.AppConfigReader/g' {} \;

    # Fix ThreadLocalRandom import if needed
    find src -name "*.java" -exec sed -i \
        's/import java\.util\.ThreadLocalRandom;/import java.util.concurrent.ThreadLocalRandom;/g' {} \;

    mvn clean package -DskipTests -q && echo "    $app: BUILD SUCCESS" || {
        echo "    $app: BUILD FAILURE"
        exit 1
    }
    cd ..
done

echo ""
echo "==> All three apps built successfully."
echo ""
echo "    JARs:"
echo "    echo-service/target/echo-service-1.0.0.jar"
echo "    random-counter/target/random-counter-1.0.0.jar"
echo "    health-poller/target/health-poller-1.0.0.jar"
