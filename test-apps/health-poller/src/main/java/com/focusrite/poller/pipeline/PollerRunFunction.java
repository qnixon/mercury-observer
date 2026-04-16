package com.focusrite.poller.pipeline;

import com.focusrite.poller.telemetry.ObserverClient;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.platformlambda.core.util.AppConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Polls all health endpoints configured in poller.targets.
 * Emits one function telemetry event per target (with response time as exec_time_ms)
 * and one flow telemetry event summarising the full poll run.
 *
 * A target is "failed" if it returns non-200 or times out.
 * This generates realistic cross-service awareness data in the observer dashboard.
 */
@PreLoad(route = "v1.poller.run", instances = 5)
public class PollerRunFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(PollerRunFunction.class);
    private static final ObserverClient observer = new ObserverClient("health-poller");

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS    = 5000;

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        AppConfigReader config  = AppConfigReader.getInstance();
        String targetsConfig    = config.getProperty("poller.targets", "");

        String runId     = "RUN-" + UUID.randomUUID().toString().substring(0, 8);
        String startedAt = Instant.now().toString();
        String flowId    = "poller-flow";

        List<Map<String, Object>> results = new ArrayList<>();
        int succeeded = 0;
        int failed    = 0;

        if (targetsConfig.isBlank()) {
            log.warn("No poller.targets configured");
        } else {
            for (String target : targetsConfig.split(",")) {
                String[] parts = target.trim().split("\\|");
                if (parts.length != 2) continue;

                String name = parts[0].trim();
                String url  = parts[1].trim();

                log.info("Polling {} — {}", name, url);

                long    start      = System.currentTimeMillis();
                boolean ok         = false;
                int     httpStatus = 0;
                String  body       = "";

                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                    conn.setReadTimeout(READ_TIMEOUT_MS);

                    httpStatus = conn.getResponseCode();
                    ok = (httpStatus >= 200 && httpStatus < 300);

                    if (ok) {
                        try (InputStream is = conn.getInputStream()) {
                            body = new String(is.readAllBytes());
                        }
                    }
                    conn.disconnect();

                } catch (Exception e) {
                    log.warn("Poll failed for {}: {}", name, e.getMessage());
                    httpStatus = 0;
                    body       = e.getMessage();
                }

                long execMs = System.currentTimeMillis() - start;

                if (ok) {
                    log.info("  {} → {} ({}ms)", name, httpStatus, execMs);
                    succeeded++;
                } else {
                    log.warn("  {} → FAILED status={} ({}ms)", name, httpStatus, execMs);
                    failed++;
                }

                // Emit one telemetry event per polled service
                // route name encodes the target service name for easy filtering
                observer.function(flowId, runId, "v1.poll." + name,
                        execMs, ok, ok ? 200 : 500);

                Map<String, Object> result = new HashMap<>();
                result.put("service",     name);
                result.put("url",         url);
                result.put("status",      httpStatus);
                result.put("success",     ok);
                result.put("response_ms", execMs);
                result.put("body",        body.length() > 200
                        ? body.substring(0, 200) + "..." : body);
                results.add(result);
            }
        }

        boolean runSuccess = failed == 0;
        log.info("Poll complete: {} up, {} down", succeeded, failed);

        // Emit flow-level telemetry
        observer.flow(flowId, runId, startedAt,
                succeeded + failed, succeeded, failed, runSuccess);

        Map<String, Object> response = new HashMap<>();
        response.put("app",       "health-poller");
        response.put("run_id",    runId);
        response.put("total",     succeeded + failed);
        response.put("up",        succeeded);
        response.put("down",      failed);
        response.put("success",   runSuccess);
        response.put("results",   results);
        response.put("polled_at", Instant.now().toString());
        return response;
    }
}
