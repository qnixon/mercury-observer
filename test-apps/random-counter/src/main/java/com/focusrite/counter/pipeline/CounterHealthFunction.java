package com.focusrite.counter.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.time.Instant;
import java.util.Map;

@PreLoad(route = "v1.counter.health", instances = 5, isPrivate = false)
public class CounterHealthFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {
        return Map.of(
            "status",    "ok",
            "service",   "random-counter",
            "port",      8088,
            "timestamp", Instant.now().toString()
        );
    }
}
