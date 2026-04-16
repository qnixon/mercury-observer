package com.focusrite.observer.pipeline;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@PreLoad(route = "v1.observer.exception.handler", instances = 5)
public class ObserverExceptionHandler
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(ObserverExceptionHandler.class);

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        int    status  = toInt(input.get("status"), 500);
        String message = (String) input.getOrDefault("message", "Internal error");

        log.error("Observer exception — status={} message={}", status, message);

        Map<String, Object> response = new HashMap<>();
        response.put("status",  status);
        response.put("error",   message);
        response.put("success", false);
        return response;
    }

    private int toInt(Object val, int def) {
        if (val == null) return def;
        try { return Integer.parseInt(val.toString()); }
        catch (NumberFormatException e) { return def; }
    }
}
