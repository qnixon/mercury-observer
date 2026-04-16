package com.focusrite.observer.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.time.Instant;
import java.util.Map;

@PreLoad(route = "v1.health.check", instances = 5, isPrivate = false)
public class HealthCheckFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {
        return Map.of(
            "status",    "ok",
            "service",   "mercury-observer",
            "timestamp", Instant.now().toString()
        );
    }
}
