# Mercury Observer — Getting Started

A self-contained telemetry dashboard for Mercury Composable applications. Runs locally with no cloud dependencies — just Java and a properties file.

---

## Prerequisites

### Java 21

Verify your Java version:

```bash
java -version
```

If Java 21 is not installed, download it from [adoptium.net](https://adoptium.net).

### Mercury Composable 4.4.4

Mercury Observer is built on Mercury Composable and requires its libraries to be present in your local Maven repository. Clone and build Mercury Composable from source:

```bash
git clone https://github.com/Accenture/mercury-composable
cd mercury-composable
mvn clean install -DskipTests
```

This installs the Mercury libraries into `~/.m2/repository/org/platformlambda/`. You only need to do this once.

---

## Installation

### Step 1 — Extract the archive

```bash
tar -xf mercury-observer-portable.tar.gz
cd mercury-observer-portable
```

### Step 2 — Run setup

The setup script checks your Java version, verifies Mercury Composable is installed, creates `observer.properties` with default settings, and creates the `data/` directory where CSV files will be written.

```bash
# Mac / Linux
chmod +x setup.sh && ./setup.sh

# Windows
setup.bat
```

### Step 3 — Build the JAR

```bash
mvn clean package -DskipTests
```

Build takes roughly 30–60 seconds on first run.

### Step 4 — Start the observer

```bash
# Mac / Linux
chmod +x start.sh && ./start.sh

# Windows
start.bat

# Or directly
java -jar target/mercury-observer-portable-1.0.0.jar
```

### Step 5 — Open the dashboard

Once the app has started (you'll see the Spring Boot banner then silence), open the dashboard in your browser:

```
http://localhost:8086/dashboard
```

The dashboard will show empty data panels until a monitored app sends its first telemetry event. That's expected — continue to the next section to connect your first app.

---

## Configuration

All settings live in `observer.properties`, created by the setup script in the same directory as the JAR. Edit it before starting the observer. No rebuild is needed — just edit and restart.

```properties
# Port the observer listens on
observer.port=8086

# Directory where CSV files are written
observer.data.dir=./data

# Rows shown in dashboard tables
observer.dashboard.recent.runs=50

# BigQuery — leave disabled for local use
observer.bigquery.enabled=false
observer.bigquery.project.id=
observer.bigquery.dataset=prices
```

The observer looks for `observer.properties` in the directory where you run the JAR first, then in your home directory (`~/observer.properties`). Built-in defaults are used if neither is found.

---

## Starting the Observer

Use `start.sh` for interactive use — it prints the dashboard URL and runs in the foreground. For background or server use, run with `nohup`:

```bash
# Background (server / VM)
nohup java -Xmx256m -jar target/mercury-observer-portable-1.0.0.jar \
    > observer.log 2>&1 &

# Verify it started
curl http://localhost:8086/api/health
# → { "status": "ok", "service": "mercury-observer" }
```

---

## The Dashboard

The dashboard at `/dashboard` auto-refreshes every 30 seconds and shows four panels.

**CSV Files** — The top row shows the current size and row count of both CSV files, with direct download links. Use this to confirm telemetry is being received.

**Application Summary** — One card per monitored app showing total runs, success rate, average duration, last run time, total function executions, and average execution time. A new card appears automatically when a new app name is seen for the first time.

**Recent Flow Runs and Errors** — A table of the most recent flow run completions across all apps, with status, duration, and task counts. Click any row to expand and see the individual function executions for that run. The errors panel shows recent failures from both flow runs and individual function calls.

**Function Execution Detail** — The bottom table shows the 50 most recent function execution events across all apps — route name, execution time, status, and timestamp.

---

## Sending Telemetry

Mercury Observer receives telemetry via two HTTP POST endpoints. Any Mercury Composable app can send events directly — no shared libraries or event bus connection required.

### Function execution event

Send one of these after each significant function call in your flow.

`POST /api/telemetry/function`

```json
{
  "app_name":      "my-app",
  "flow_id":       "my-flow",
  "run_id":        "RUN-abc123",
  "route":         "v1.my.function",
  "exec_time_ms":  341.0,
  "round_trip_ms": 0.0,
  "success":       true,
  "status":        200,
  "trace_id":      "abc12345",
  "extra":         "{}"
}
```

### Flow run completion event

Send one of these when a flow run finishes, whether it succeeded or failed.

`POST /api/telemetry/flow`

```json
{
  "app_name":        "my-app",
  "flow_id":         "my-flow",
  "run_id":          "RUN-abc123",
  "started_at":      "2024-10-21T07:00:00Z",
  "completed_at":    "2024-10-21T07:08:43Z",
  "duration_ms":     523000,
  "tasks_total":     20,
  "tasks_succeeded": 19,
  "tasks_failed":    1,
  "trigger":         "http",
  "success":         false,
  "error_message":   "1 task(s) failed"
}
```

### Quick test

Verify the observer is accepting events:

```bash
curl -X POST http://localhost:8086/api/telemetry/function \
  -H "Content-Type: application/json" \
  -d '{"app_name":"test","flow_id":"test-flow","run_id":"RUN-001",
       "route":"v1.test","exec_time_ms":100,"success":true,"status":200}'
```

You should see `{"success":true}` in response and a new row appear in the dashboard.

---

## ObserverClient

The `client/ObserverClient.java` file included in the distribution is a self-contained helper class you can copy into any Mercury Composable app. It wraps the HTTP POST calls and reads its configuration from your app's `application.properties`.

### Setup in your app

Copy `ObserverClient.java` into your project and update the package name. Then add two lines to your `application.properties`:

```properties
observer.enabled=true
observer.url=http://localhost:8086
```

### Usage

```java
// Create once per class (or as a static field)
ObserverClient observer = new ObserverClient("my-app-name");

// After a function executes:
observer.function("my-flow", runId, "v1.my.function",
        execTimeMs, success, statusCode);

// After a flow run completes:
observer.flow("my-flow", runId, startedAt,
        totalTasks, succeededTasks, failedTasks, success);
```

The client uses a 2-second connect timeout and never throws exceptions — if the observer is unreachable, the error is logged at DEBUG level and your app continues normally. Telemetry emission never blocks or fails your main pipeline.

---

## CSV Export

All telemetry is stored in two rolling CSV files in the configured data directory. Both files use standard RFC 4180 format with headers and can be opened directly in Excel, Google Sheets, or any data tool.

| File | Contents |
|---|---|
| `function_executions.csv` | One row per function call — app name, flow, run ID, route, execution time, success, status, timestamp |
| `flow_runs.csv` | One row per completed flow run — app name, flow, run ID, start/end times, duration, task counts, success |

Download either file from the dashboard, or via the API:

```bash
curl http://localhost:8086/api/csv/function-executions -o function_executions.csv
curl http://localhost:8086/api/csv/flow-runs -o flow_runs.csv
```

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/dashboard` | Live dashboard UI |
| GET | `/api/health` | Health check |
| POST | `/api/telemetry/function` | Ingest a function execution event |
| POST | `/api/telemetry/flow` | Ingest a flow run completion event |
| GET | `/api/csv/status` | CSV file sizes and row counts |
| GET | `/api/csv/function-executions` | Download function_executions.csv |
| GET | `/api/csv/flow-runs` | Download flow_runs.csv |
| GET | `/api/dashboard/runs` | Recent flow runs as JSON |
| GET | `/api/dashboard/executions` | Function executions as JSON |
| GET | `/api/dashboard/stats` | Per-app summary statistics |
| GET | `/api/dashboard/errors` | Recent failures |

---

## Config Reference

| Property | Default | Description |
|---|---|---|
| `observer.port` | `8086` | HTTP port the observer listens on |
| `observer.data.dir` | `./data` | Directory for CSV files. Absolute or relative paths both work. Created automatically if missing. |
| `observer.dashboard.recent.runs` | `50` | Number of recent flow runs shown in the dashboard table |
| `observer.bigquery.enabled` | `false` | Set to `true` to also write telemetry to Google BigQuery |
| `observer.bigquery.project.id` | — | GCP project ID (required when BigQuery enabled) |
| `observer.bigquery.dataset` | `prices` | BigQuery dataset name |
| `observer.bigquery.table.function.executions` | `function_executions` | BigQuery table for function execution events |
| `observer.bigquery.table.flow.runs` | `flow_runs` | BigQuery table for flow run events |

---

## BigQuery (Optional)

For production deployments on GCP, the observer can write telemetry to BigQuery in addition to CSV. This enables long-term retention and SQL-based querying across historical runs.

### 1. Create the tables

```bash
bq mk --table YOUR_PROJECT:YOUR_DATASET.function_executions \
  app_name:STRING,flow_id:STRING,run_id:STRING,route:STRING,\
exec_time_ms:FLOAT,round_trip_ms:FLOAT,success:BOOLEAN,\
status:INTEGER,trace_id:STRING,timestamp:TIMESTAMP,extra:STRING

bq mk --table YOUR_PROJECT:YOUR_DATASET.flow_runs \
  app_name:STRING,flow_id:STRING,run_id:STRING,\
started_at:TIMESTAMP,completed_at:TIMESTAMP,duration_ms:INTEGER,\
tasks_total:INTEGER,tasks_succeeded:INTEGER,tasks_failed:INTEGER,\
trigger:STRING,success:BOOLEAN,error_message:STRING,recorded_at:TIMESTAMP
```

### 2. Set up credentials

```bash
# On a GCP VM: uses the VM's attached service account automatically

# Locally with gcloud:
gcloud auth application-default login

# With a service account key file:
export GOOGLE_APPLICATION_CREDENTIALS=/path/to/key.json
```

### 3. Enable in observer.properties

```properties
observer.bigquery.enabled=true
observer.bigquery.project.id=your-project-id
observer.bigquery.dataset=your-dataset
```

Restart the observer — it will now write to both CSV and BigQuery on every event.

---

## Test Apps

The `mercury-test-apps` distribution includes three simple Mercury Composable apps for validating that the observer correctly monitors multiple apps simultaneously.

| App | Port | What it does |
|---|---|---|
| `echo-service` | 8087 | Echoes request body back. Always succeeds. Validates the happy path. |
| `random-counter` | 8088 | Counts to a random number with configurable failure rate. Generates mixed success/failure telemetry. |
| `health-poller` | 8089 | Polls health endpoints of all running services and reports response times per service. |

### Build and run all three

```bash
cd mercury-test-apps
chmod +x build-all.sh run-all.sh test-all.sh
./build-all.sh   # compile all three apps
./run-all.sh     # start in background
./test-all.sh    # fire test requests to generate dashboard data
```

After running `./test-all.sh`, refresh the dashboard — you should see four app cards: the three test apps plus any production apps already sending telemetry.

### Stop all three

```bash
./stop-all.sh
```
