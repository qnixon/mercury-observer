# Mercury Test Apps

Three simple Mercury Composable apps for validating that Mercury Observer
can monitor multiple apps simultaneously.

---

## Apps

| App | Port | What it does |
|---|---|---|
| **echo-service** | 8087 | Echoes request body back. Always succeeds. Validates the happy path. |
| **random-counter** | 8088 | Counts to a random number, randomly failing some steps. Validates mixed success/failure telemetry. |
| **health-poller** | 8089 | Polls health endpoints of all running services. Shows cross-app awareness and response times. |

All three send telemetry to Mercury Observer after every request.

---

## Prerequisites

- Java 21, Maven 3.9+
- Mercury Composable 4.4.4 installed to local `.m2`
- Mercury Observer running on port 8086

---

## Build

```bash
cd mercury-test-apps
chmod +x build-all.sh
./build-all.sh
```

---

## Run

```bash
chmod +x run-all.sh
./run-all.sh
```

This starts all three apps in the background and runs health checks.

---

## Generate test data

```bash
chmod +x test-all.sh
./test-all.sh
```

This fires:
- 5 echo requests → 5 function executions + 5 flow runs in observer
- 3 counter requests → ~30 function executions + 3 flow runs (with random failures)
- 2 poll requests → ~8 function executions + 2 flow runs (one per polled service)

After running, open the Mercury Observer dashboard and you should see
all four apps (including `focusrite-price-monitor`) in the Application
summary section.

---

## Stop

```bash
chmod +x stop-all.sh
./stop-all.sh
```

---

## Endpoints

**echo-service** (port 8087):
```bash
# Echo a message
curl -X POST http://localhost:8087/api/echo \
  -H "Content-Type: application/json" \
  -d '{"message": "hello world"}'

# Health check
curl http://localhost:8087/api/health
```

**random-counter** (port 8088):
```bash
# Count to random N with 20% failure rate
curl -X POST http://localhost:8088/api/count

# Count to 15 with 50% failure rate
curl -X POST http://localhost:8088/api/count \
  -H "Content-Type: application/json" \
  -d '{"max": 15, "fail_pct": 50}'

# Health check
curl http://localhost:8088/api/health
```

**health-poller** (port 8089):
```bash
# Poll all configured health endpoints
curl -X POST http://localhost:8089/api/poll

# Health check
curl http://localhost:8089/api/health
```

---

## What to look for in the dashboard

After running `./test-all.sh`, the Mercury Observer dashboard should show:

- **Application summary** — 4 stat cards: `focusrite-price-monitor`,
  `echo-service`, `random-counter`, `health-poller`
- **Recent flow runs** — a mix of successful and failed runs from
  `random-counter` mixed in with `echo-service` and `health-poller` runs
- **Recent errors** — failed counter steps visible in the errors panel
- **Function execution detail** — click any `random-counter` row to see
  all the individual step executions (`v1.counter.step.1`, `v1.counter.step.2`, etc.)
- **CSV files** — both `function_executions.csv` and `flow_runs.csv` should
  have grown with new rows from all three apps

---

## Logs

```bash
tail -f /tmp/echo-service.log
tail -f /tmp/random-counter.log
tail -f /tmp/health-poller.log
```
