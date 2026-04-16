package com.focusrite.observer.dashboard;

import com.focusrite.observer.ObserverConfig;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

@PreLoad(route = "v1.dashboard.flow.runs", instances = 3, isPrivate = false)
public class FlowRunsFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(FlowRunsFunction.class);

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) throws Exception {
        int    limit     = input.get("limit") != null
                ? Integer.parseInt(input.get("limit").toString())
                : ObserverConfig.getInstance().recentRuns();
        String appFilter = input.get("app") != null ? input.get("app").toString() : null;

        List<Map<String, Object>> rows;
        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            String project   = DashboardQueryService.projectId();
            String dataset   = DashboardQueryService.dataset();
            String appClause = appFilter != null ? "AND app_name = '" + appFilter + "'" : "";
            String sql = String.format(
                "SELECT app_name, flow_id, run_id, started_at, completed_at, duration_ms," +
                " tasks_total, tasks_succeeded, tasks_failed, trigger, success, error_message, recorded_at" +
                " FROM `%s.%s.flow_runs` WHERE 1=1 %s ORDER BY recorded_at DESC LIMIT %d",
                project, dataset, appClause, limit);
            rows = DashboardQueryService.query(sql);
        } else {
            rows = CsvDashboardService.readFlowRuns(limit, appFilter);
        }
        return Map.of("runs", rows, "count", rows.size());
    }
}
