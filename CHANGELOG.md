# Changelog

All notable changes to Mercury Observer are documented here.

---

## [1.0.0] — 2026-04-16

Initial release.

### Features

- Telemetry ingestion via HTTP POST — function execution and flow run events
- CSV storage — two rolling files (`function_executions.csv`, `flow_runs.csv`)
- Live dashboard at `/dashboard` with auto-refresh every 30 seconds
- Four dashboard panels: CSV file status, per-app summary cards, recent flow runs, recent errors
- Click-to-expand flow run rows showing individual function executions
- CSV download endpoints for both files
- Optional Google BigQuery integration (`observer.bigquery.enabled=true`)
- External `observer.properties` configuration — no rebuild needed to change settings
- Auto-detection of installed Mercury Composable version at setup time
- `setup.sh` / `setup.bat` — prerequisite checks, config creation, version patching
- `start.sh` / `start.bat` — launch scripts
- `client/ObserverClient.java` — self-contained telemetry client for monitored apps
- Three test apps: `echo-service`, `random-counter`, `health-poller`
- `build-all.sh`, `run-all.sh`, `test-all.sh`, `stop-all.sh` scripts for test apps
