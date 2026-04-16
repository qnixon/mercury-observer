#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# stop-all.sh — Stop all three test apps
# ─────────────────────────────────────────────────────────────────────────────

echo "==> Stopping test apps..."
pkill -f "echo-service-1.0.0.jar"    2>/dev/null && echo "  echo-service stopped"    || echo "  echo-service was not running"
pkill -f "random-counter-1.0.0.jar"  2>/dev/null && echo "  random-counter stopped"  || echo "  random-counter was not running"
pkill -f "health-poller-1.0.0.jar"   2>/dev/null && echo "  health-poller stopped"   || echo "  health-poller was not running"
echo "==> Done."
