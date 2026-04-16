package com.focusrite.echo.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.time.Instant;
import java.util.Map;

@PreLoad(route = "v1.health", instances = 5, isPrivate = false)
public class EchoHealthFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {
        return Map.of(
            "status",    "ok",
            "service",   "echo-service",
            "port",      8087,
            "timestamp", Instant.now().toString()
        );
    }
}
