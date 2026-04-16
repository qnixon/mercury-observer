#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# run-all.sh — Start all three test apps in the background
# Run from the mercury-test-apps/ directory after building
# ─────────────────────────────────────────────────────────────────────────────

echo "==> Starting echo-service on port 8087..."
nohup java -Xmx128m -jar echo-service/target/echo-service-1.0.0.jar \
    > /tmp/echo-service.log 2>&1 &
echo "    PID: $!"

echo "==> Starting random-counter on port 8088..."
nohup java -Xmx128m -jar random-counter/target/random-counter-1.0.0.jar \
    > /tmp/random-counter.log 2>&1 &
echo "    PID: $!"

echo "==> Starting health-poller on port 8089..."
nohup java -Xmx128m -jar health-poller/target/health-poller-1.0.0.jar \
    > /tmp/health-poller.log 2>&1 &
echo "    PID: $!"

echo ""
echo "==> Waiting 20 seconds for apps to start..."
sleep 20

echo ""
echo "==> Health checks:"
curl -s http://localhost:8087/api/health | python3 -c "import sys,json; d=json.load(sys.stdin); print('  echo-service:   ', d.get('status','?'))"
curl -s http://localhost:8088/api/health | python3 -c "import sys,json; d=json.load(sys.stdin); print('  random-counter: ', d.get('status','?'))"
curl -s http://localhost:8089/api/health | python3 -c "import sys,json; d=json.load(sys.stdin); print('  health-poller:  ', d.get('status','?'))"

echo ""
echo "==> Logs:"
echo "    tail -f /tmp/echo-service.log"
echo "    tail -f /tmp/random-counter.log"
echo "    tail -f /tmp/health-poller.log"
