# Mercury Observer

A self-contained telemetry dashboard for [Mercury Composable](https://github.com/Accenture/mercury-composable) applications. Receives telemetry from any number of running apps, stores it in local CSV files, and serves a live dashboard — with no cloud account required.

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Mercury Composable](https://img.shields.io/badge/Mercury%20Composable-4.4.x-blue)
![License](https://img.shields.io/badge/license-Apache%202.0-green)

---

## What it does

- Receives function execution and flow run telemetry from any Mercury Composable app via HTTP POST
- Stores telemetry in local CSV files — no database or cloud account needed
- Serves a live auto-refreshing dashboard at `http://localhost:8086/dashboard`
- Monitors multiple apps simultaneously — each app appears as its own card in the dashboard
- Optionally writes to Google BigQuery for long-term retention and SQL querying

---

## Repository structure

```
mercury-observer/
├── src/                         # Observer source code
├── client/
│   └── ObserverClient.java      # Copy into your app to send telemetry
├── docs/
│   └── getting-started.md       # Full setup and usage guide
├── test-apps/                   # Three sample apps for validation
│   ├── echo-service/            # Always succeeds — validates happy path
│   ├── random-counter/          # Random failures — validates error tracking
│   └── health-poller/           # Polls other services — validates multi-app
├── observer.properties.template # User configuration template
├── setup.sh / setup.bat         # Setup scripts
├── start.sh / start.bat         # Start scripts
└── pom.xml
```

---

## Quick start

**Prerequisites:** Java 21, Maven 3.8+, Mercury Composable built from source

```bash
# 1. Clone
git clone https://github.com/YOUR_USERNAME/mercury-observer
cd mercury-observer

# 2. Setup — checks prereqs, creates observer.properties, auto-detects Mercury version
chmod +x setup.sh && ./setup.sh

# 3. Build
mvn clean package -DskipTests

# 4. Start
chmod +x start.sh && ./start.sh
```

Open `http://localhost:8086/dashboard` in your browser.

For full setup instructions see [docs/getting-started.md](docs/getting-started.md).

---

## Adding telemetry to your app

Copy `client/ObserverClient.java` into your Mercury Composable project, update the package name, and add two lines to your `application.properties`:

```properties
observer.enabled=true
observer.url=http://localhost:8086
```

Then call it after key operations:

```java
ObserverClient observer = new ObserverClient("my-app-name");

// After a function executes:
observer.function("my-flow", runId, "v1.my.function", execTimeMs, success, 200);

// After a flow run completes:
observer.flow("my-flow", runId, startedAt, total, succeeded, failed, success);
```

The client is fire-and-forget — if the observer is unreachable, your app continues normally.

---

## Configuration

Edit `observer.properties` (created by `setup.sh`) before starting:

```properties
observer.port=8086
observer.data.dir=./data
observer.dashboard.recent.runs=50

# Optional BigQuery integration
observer.bigquery.enabled=false
observer.bigquery.project.id=your-gcp-project
```

See [docs/getting-started.md](docs/getting-started.md) for the full configuration reference.

---

## Test apps

The `test-apps/` directory contains three simple Mercury Composable apps for validating multi-app monitoring.

```bash
cd test-apps
chmod +x build-all.sh run-all.sh test-all.sh
./build-all.sh   # build all three
./run-all.sh     # start in background
./test-all.sh    # fire test requests to populate the dashboard
```

| App | Port | Purpose |
|---|---|---|
| `echo-service` | 8087 | Always succeeds — validates happy path |
| `random-counter` | 8088 | Random failures — validates error tracking |
| `health-poller` | 8089 | Polls other services — validates multi-app monitoring |

---

## Requirements

- Java 21+
- Maven 3.8+
- Mercury Composable 4.4.x installed to local `.m2`:
  ```bash
  git clone https://github.com/Accenture/mercury-composable
  cd mercury-composable && mvn clean install -DskipTests
  ```

---

## License

Apache License 2.0 — see [LICENSE](LICENSE) for details.
