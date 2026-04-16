#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# test-all.sh — Fire test requests at all three apps
# Run after run-all.sh to generate telemetry data in Mercury Observer
# ─────────────────────────────────────────────────────────────────────────────

echo "==> Sending 5 echo requests..."
for i in 1 2 3 4 5; do
    curl -s -X POST http://localhost:8087/api/echo \
        -H "Content-Type: application/json" \
        -d "{\"message\": \"Hello from test run $i\", \"run\": $i}" \
        | python3 -c "import sys,json; d=json.load(sys.stdin); print('  echo $i: ', d.get('echo','?')[:40])"
    sleep 1
done

echo ""
echo "==> Sending 3 counter requests (mixed success/failure)..."
for i in 1 2 3; do
    curl -s -X POST http://localhost:8088/api/count \
        -H "Content-Type: application/json" \
        -d '{"max": 10, "fail_pct": 30}' \
        | python3 -c "import sys,json; d=json.load(sys.stdin); print('  counter $i: target=', d.get('target','?'), 'succeeded=', d.get('succeeded','?'), 'failed=', d.get('failed','?'))"
    sleep 2
done

echo ""
echo "==> Sending 2 health poll requests..."
for i in 1 2; do
    curl -s -X POST http://localhost:8089/api/poll \
        | python3 -c "import sys,json; d=json.load(sys.stdin); print('  poll $i: up=', d.get('up','?'), 'down=', d.get('down','?'))"
    sleep 2
done

echo ""
echo "==> Done. Check the Mercury Observer dashboard:"
echo "    http://YOUR_VM_IP:8086/dashboard"
echo ""
echo "==> You should see 4 apps in the dashboard:"
echo "    focusrite-price-monitor"
echo "    echo-service"
echo "    random-counter"
echo "    health-poller"
