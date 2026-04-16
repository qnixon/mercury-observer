# Contributing to Mercury Observer

Thank you for your interest in contributing. This document explains how to get set up and what to keep in mind when making changes.

---

## Getting started

1. Fork the repository and clone your fork
2. Follow the [Getting Started guide](docs/getting-started.md) to set up the project locally
3. Make your changes on a feature branch: `git checkout -b feature/my-improvement`
4. Test your changes using the [test apps](test-apps/) to confirm multi-app monitoring still works
5. Open a pull request with a clear description of what you changed and why

---

## Project structure

The observer is a standard Maven project. Key areas:

- `src/main/java/com/focusrite/observer/csv/` — CSV storage layer
- `src/main/java/com/focusrite/observer/bigquery/` — optional BigQuery layer
- `src/main/java/com/focusrite/observer/dashboard/` — dashboard API functions
- `src/main/java/com/focusrite/observer/pipeline/` — health check and exception handler
- `src/main/resources/static/dashboard.html` — the dashboard UI (single HTML file)
- `src/main/resources/flows/` — Mercury Composable flow definitions
- `client/ObserverClient.java` — standalone telemetry client for monitored apps

---

## Guidelines

**Keep it portable.** The observer's primary value is that it works without any cloud dependencies. Changes that introduce mandatory external services (databases, message queues, cloud APIs) are unlikely to be accepted. BigQuery support exists as an opt-in feature, not a requirement.

**Keep `ObserverClient.java` self-contained.** This file is designed to be copied into any Mercury Composable project. It must have zero dependencies beyond the JDK and must not import any Mercury Composable classes. Do not add dependencies to it.

**Test with the test apps.** Before submitting a pull request, run `./test-apps/build-all.sh`, `./test-apps/run-all.sh`, and `./test-apps/test-all.sh` to confirm all three apps report correctly to the dashboard.

**Mercury version compatibility.** The `setup.sh` script auto-detects the installed Mercury Composable version and patches `pom.xml` before the build. If you make changes that require a specific minimum Mercury version, update the version check in `setup.sh` accordingly.

---

## Reporting issues

Please open a GitHub issue with:
- Your Java version (`java -version`)
- Your Mercury Composable version (check `~/.m2/repository/org/platformlambda/platform-core/`)
- The full error output
- Steps to reproduce
