package com.focusrite.observer.bigquery;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@PreLoad(route = "v1.write.flow.run", instances = 5)
public class WriteFlowRunFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(WriteFlowRunFunction.class);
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

        String now = Instant.now().toString();

        Map<String, Object> row = new HashMap<>();
        row.put("app_name",        str(event, "app_name",        "unknown"));
        row.put("flow_id",         str(event, "flow_id",          "unknown"));
        row.put("run_id",          str(event, "run_id",           "unknown"));
        row.put("started_at",      str(event, "started_at",       now));
        row.put("completed_at",    str(event, "completed_at",     now));
        row.put("duration_ms",     longVal(event, "duration_ms",  0L));
        row.put("tasks_total",     intVal(event, "tasks_total",   0));
        row.put("tasks_succeeded", intVal(event, "tasks_succeeded",0));
        row.put("tasks_failed",    intVal(event, "tasks_failed",  0));
        row.put("trigger",         str(event, "trigger",          "http"));
        row.put("success",         bool(event, "success",         true));
        row.put("error_message",   str(event, "error_message",    ""));
        row.put("recorded_at",     now);

        boolean ok = StorageService.writeFlowRun(row);

        log.info("Flow run: app={} flow={} run={} success={}",
                row.get("app_name"), row.get("flow_id"),
                row.get("run_id"),   row.get("success"));

        return Map.of("success", ok);
    }

    private String  str(Map<String,Object> m, String k, String d)   { Object v=m.get(k); return v!=null?v.toString():d; }
    private long    longVal(Map<String,Object> m, String k, long d) { Object v=m.get(k); if(v==null)return d; try{return Long.parseLong(v.toString());}catch(Exception e){return d;} }
    private int     intVal(Map<String,Object> m, String k, int d)   { Object v=m.get(k); if(v==null)return d; try{return Integer.parseInt(v.toString());}catch(Exception e){return d;} }
    private boolean bool(Map<String,Object> m, String k, boolean d) { Object v=m.get(k); return v!=null?Boolean.parseBoolean(v.toString()):d; }
}
