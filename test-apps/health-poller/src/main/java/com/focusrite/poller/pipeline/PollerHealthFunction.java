package com.focusrite.poller.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.time.Instant;
import java.util.Map;

@PreLoad(route = "v1.poller.health", instances = 5, isPrivate = false)
public class PollerHealthFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {
        return Map.of(
            "status",    "ok",
            "service",   "health-poller",
            "port",      8089,
            "timestamp", Instant.now().toString()
        );
    }
}
