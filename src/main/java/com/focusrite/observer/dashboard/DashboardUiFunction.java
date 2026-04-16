package com.focusrite.observer.dashboard;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@PreLoad(route = "v1.dashboard.ui", instances = 3, isPrivate = false)
public class DashboardUiFunction
        implements TypedLambdaFunction<Map<String, Object>, String> {

    @Override
    public String handleEvent(Map<String, String> headers,
                               Map<String, Object> input,
                               int instance) throws Exception {
        InputStream is = getClass().getResourceAsStream("/static/dashboard.html");
        if (is == null) return "<html><body><h1>Dashboard not found</h1></body></html>";
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }
}
