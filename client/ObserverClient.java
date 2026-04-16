// Copy this file into your app and change the package name.
// package your.app.telemetry;


import org.platformlambda.core.util.AppConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

/**
 * Posts telemetry events to Mercury Observer.
 * Self-contained — no Mercury event bus dependency.
 */
public class ObserverClient {

    private static final Logger log = LoggerFactory.getLogger(ObserverClient.class);

    private final String appName;
    private final String observerUrl;
    private final boolean enabled;

    public ObserverClient(String appName) {
        this.appName = appName;
        AppConfigReader config = AppConfigReader.getInstance();
        this.observerUrl = config.getProperty("observer.url", "http://localhost:8086");
        this.enabled     = Boolean.parseBoolean(
                config.getProperty("observer.enabled", "true"));
    }

    public void function(String flowId, String runId, String route,
                          long execMs, boolean success, int status) {
        if (!enabled) return;
        String json = String.format(
            "{\"app_name\":\"%s\",\"flow_id\":\"%s\",\"run_id\":\"%s\"," +
            "\"route\":\"%s\",\"exec_time_ms\":%.2f,\"round_trip_ms\":0.0," +
            "\"success\":%b,\"status\":%d,\"trace_id\":\"%s\",\"extra\":\"{}\"}",
            appName, flowId, runId, route, (double) execMs,
            success, status,
            UUID.randomUUID().toString().substring(0, 8));
        post(observerUrl + "/api/telemetry/function", json);
    }

    public void flow(String flowId, String runId, String startedAt,
                      int total, int succeeded, int failed, boolean success) {
        if (!enabled) return;
        String completedAt = Instant.now().toString();
        long durationMs = 0;
        try {
            durationMs = Instant.parse(completedAt).toEpochMilli()
                       - Instant.parse(startedAt).toEpochMilli();
        } catch (Exception ignore) {}

        String json = String.format(
            "{\"app_name\":\"%s\",\"flow_id\":\"%s\",\"run_id\":\"%s\"," +
            "\"started_at\":\"%s\",\"completed_at\":\"%s\",\"duration_ms\":%d," +
            "\"tasks_total\":%d,\"tasks_succeeded\":%d,\"tasks_failed\":%d," +
            "\"trigger\":\"http\",\"success\":%b,\"error_message\":\"%s\"}",
            appName, flowId, runId, startedAt, completedAt, durationMs,
            total, succeeded, failed, success,
            failed > 0 ? failed + " task(s) failed" : "");
        post(observerUrl + "/api/telemetry/flow", json);
    }

    private void post(String endpoint, String json) {
        try {
            HttpURLConnection conn = (HttpURLConnection)
                    new URL(endpoint).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(3000);
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }
            int code = conn.getResponseCode();
            conn.disconnect();
            log.debug("Telemetry → observer: HTTP {}", code);
        } catch (Exception e) {
            log.debug("Observer unreachable: {}", e.getMessage());
        }
    }
}
