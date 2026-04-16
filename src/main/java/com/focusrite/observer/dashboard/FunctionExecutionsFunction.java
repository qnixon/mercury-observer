package com.focusrite.observer.dashboard;

import com.focusrite.observer.ObserverConfig;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.util.List;
import java.util.Map;

@PreLoad(route = "v1.dashboard.function.executions", instances = 3, isPrivate = false)
public class FunctionExecutionsFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) throws Exception {
        int    limit     = input.get("limit") != null ? Integer.parseInt(input.get("limit").toString()) : 200;
        String runId     = input.get("run_id") != null ? input.get("run_id").toString() : null;
        String appFilter = input.get("app")    != null ? input.get("app").toString()    : null;

        List<Map<String, Object>> rows;
        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            String project = DashboardQueryService.projectId();
            String dataset = DashboardQueryService.dataset();
            String filter  = runId     != null ? "AND run_id = '"     + runId     + "'" :
                             appFilter != null ? "AND app_name = '"   + appFilter + "'" : "";
            String sql = String.format(
                "SELECT app_name, flow_id, run_id, route, exec_time_ms, round_trip_ms," +
                " success, status, trace_id, timestamp, extra" +
                " FROM `%s.%s.function_executions` WHERE 1=1 %s ORDER BY timestamp DESC LIMIT %d",
                project, dataset, filter, limit);
            rows = DashboardQueryService.query(sql);
        } else {
            rows = CsvDashboardService.readFunctionExecutions(limit, appFilter, runId);
        }
        return Map.of("executions", rows, "count", rows.size());
    }
}
