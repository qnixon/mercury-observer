package com.focusrite.echo.pipeline;

import com.focusrite.echo.telemetry.ObserverClient;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Echoes the request body back to the caller and emits telemetry.
 * Always succeeds — validates the happy path in Mercury Observer.
 */
@PreLoad(route = "v1.echo", instances = 5)
public class EchoFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(EchoFunction.class);
    private static final ObserverClient observer = new ObserverClient("echo-service");

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        long start = System.currentTimeMillis();

        String runId = input.get("run_id") != null
                ? input.get("run_id").toString()
                : "RUN-" + UUID.randomUUID().toString().substring(0, 8);

        Object body = input.get("body");
        String message = body != null ? body.toString() : "(empty)";

        log.info("Echo: {}", message);

        Map<String, Object> response = new HashMap<>();
        response.put("echo",       message);
        response.put("app",        "echo-service");
        response.put("run_id",     runId);
        response.put("timestamp",  Instant.now().toString());
        response.put("message",    "Echo service is working correctly");

        long execMs = System.currentTimeMillis() - start;
        String startedAt = Instant.now().minusMillis(execMs).toString();

        // Emit function-level telemetry
        observer.function("echo-flow", runId, "v1.echo", execMs, true, 200);

        // Emit flow-level telemetry
        observer.flow("echo-flow", runId, startedAt, 1, 1, 0, true);

        return response;
    }
}
