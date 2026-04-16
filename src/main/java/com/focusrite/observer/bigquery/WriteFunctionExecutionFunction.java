package com.focusrite.observer.bigquery;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@PreLoad(route = "v1.write.function.execution", instances = 5)
public class WriteFunctionExecutionFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(WriteFunctionExecutionFunction.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        Object rawEvent = input.get("event");
        if (rawEvent == null) {
            return Map.of("success", false, "error", "event payload is required");
        }

        Map<String, Object> event;
        if (rawEvent instanceof Map) {
            event = (Map<String, Object>) rawEvent;
        } else {
            try {
                event = mapper.readValue(rawEvent.toString(), Map.class);
            } catch (Exception e) {
                return Map.of("success", false, "error", "could not parse event: " + e.getMessage());
            }
        }

        Map<String, Object> row = new HashMap<>();
        row.put("app_name",      str(event, "app_name",      "unknown"));
        row.put("flow_id",       str(event, "flow_id",        "unknown"));
        row.put("run_id",        str(event, "run_id",         "unknown"));
        row.put("route",         str(event, "route",          "unknown"));
        row.put("exec_time_ms",  dbl(event, "exec_time_ms",   0.0));
        row.put("round_trip_ms", dbl(event, "round_trip_ms",  0.0));
        row.put("success",       bool(event, "success",       true));
        row.put("status",        intVal(event, "status",      200));
        row.put("trace_id",      str(event, "trace_id",       ""));
        row.put("timestamp",     Instant.now().toString());
        row.put("extra",         event.get("extra") != null ? event.get("extra").toString() : "{}");

        boolean ok = StorageService.writeFunctionExecution(row);

        log.debug("Function execution: app={} route={} success={}",
                row.get("app_name"), row.get("route"), row.get("success"));

        return Map.of("success", ok);
    }

    private String  str(Map<String,Object> m, String k, String d)   { Object v=m.get(k); return v!=null?v.toString():d; }
    private double  dbl(Map<String,Object> m, String k, double d)   { Object v=m.get(k); if(v==null)return d; try{return Double.parseDouble(v.toString());}catch(Exception e){return d;} }
    private int     intVal(Map<String,Object> m, String k, int d)   { Object v=m.get(k); if(v==null)return d; try{return Integer.parseInt(v.toString());}catch(Exception e){return d;} }
    private boolean bool(Map<String,Object> m, String k, boolean d) { Object v=m.get(k); return v!=null?Boolean.parseBoolean(v.toString()):d; }
}
