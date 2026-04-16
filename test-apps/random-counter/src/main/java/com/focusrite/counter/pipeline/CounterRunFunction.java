package com.focusrite.counter.pipeline;

import com.focusrite.counter.telemetry.ObserverClient;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.platformlambda.core.util.AppConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

/**
 * Counts to a random number between 3 and counter.max.
 * Each step has a counter.fail.pct % chance of "failing" (logged as failure in telemetry).
 * Emits one function telemetry event per step and one flow event at the end.
 *
 * This generates realistic mixed-success telemetry data for the observer dashboard.
 */
@PreLoad(route = "v1.counter.run", instances = 5)
public class CounterRunFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(CounterRunFunction.class);
    private static final ObserverClient observer = new ObserverClient("random-counter");

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        AppConfigReader config = AppConfigReader.getInstance();
        int maxCount  = Integer.parseInt(config.getProperty("counter.max",      "20"));
        int failPct   = Integer.parseInt(config.getProperty("counter.fail.pct", "20"));

        // Allow overrides from request body
        Map<String, Object> options = input.get("options") instanceof Map
                ? (Map<String, Object>) input.get("options") : new HashMap<>();
        if (options.containsKey("max"))      maxCount = Integer.parseInt(options.get("max").toString());
        if (options.containsKey("fail_pct")) failPct  = Integer.parseInt(options.get("fail_pct").toString());

        int target = ThreadLocalRandom.current().nextInt(3, maxCount + 1);
        String runId     = "RUN-" + UUID.randomUUID().toString().substring(0, 8);
        String startedAt = Instant.now().toString();
        String flowId    = "counter-flow";

        log.info("Counting to {} (runId={} failPct={}%)", target, runId, failPct);

        List<Map<String, Object>> steps = new ArrayList<>();
        int succeeded = 0;
        int failed    = 0;

        for (int i = 1; i <= target; i++) {
            long stepStart = System.currentTimeMillis();

            // Simulate some work
            boolean stepFailed = ThreadLocalRandom.current().nextInt(100) < failPct;
            int     stepMs     = ThreadLocalRandom.current().nextInt(10, 150);

            try { Thread.sleep(stepMs); } catch (InterruptedException ignore) {}

            long execMs = System.currentTimeMillis() - stepStart;
            int  status = stepFailed ? 500 : 200;

            if (stepFailed) {
                log.info("  step {}/{}: FAILED (simulated)", i, target);
                failed++;
            } else {
                log.info("  step {}/{}: ok ({}ms)", i, target, execMs);
                succeeded++;
            }

            // Emit one telemetry event per step
            observer.function(flowId, runId, "v1.counter.step." + i,
                    execMs, !stepFailed, status);

            Map<String, Object> stepResult = new HashMap<>();
            stepResult.put("step",    i);
            stepResult.put("success", !stepFailed);
            stepResult.put("exec_ms", execMs);
            steps.add(stepResult);
        }

        boolean runSuccess = failed == 0;
        log.info("Counter complete: target={} succeeded={} failed={}",
                target, succeeded, failed);

        // Emit flow-level telemetry
        observer.flow(flowId, runId, startedAt, target, succeeded, failed, runSuccess);

        Map<String, Object> result = new HashMap<>();
        result.put("app",       "random-counter");
        result.put("run_id",    runId);
        result.put("target",    target);
        result.put("succeeded", succeeded);
        result.put("failed",    failed);
        result.put("success",   runSuccess);
        result.put("steps",     steps);
        return result;
    }
}
