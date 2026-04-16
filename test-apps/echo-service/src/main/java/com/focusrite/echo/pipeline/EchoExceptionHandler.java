package com.focusrite.echo.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.util.Map;

@PreLoad(route = "v1.echo.exception", instances = 5)
public class EchoExceptionHandler
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {
        int    status  = input.get("status")  != null ? Integer.parseInt(input.get("status").toString())  : 500;
        String message = input.get("message") != null ? input.get("message").toString() : "Internal error";
        return Map.of("status", status, "error", message, "service", "echo-service");
    }
}
