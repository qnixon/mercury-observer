package com.focusrite.observer.dashboard;

import com.focusrite.observer.ObserverConfig;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.util.List;
import java.util.Map;

@PreLoad(route = "v1.dashboard.errors", instances = 3, isPrivate = false)
public class DashboardErrorsFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) throws Exception {
        int limit = input.get("limit") != null ? Integer.parseInt(input.get("limit").toString()) : 20;

        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            String project = DashboardQueryService.projectId();
            String dataset = DashboardQueryService.dataset();
            String runSql = String.format(
                "SELECT 'flow_run' AS error_type, app_name, flow_id, run_id," +
                " error_message AS message, completed_at AS occurred_at" +
                " FROM `%s.%s.flow_runs` WHERE success=false AND error_message IS NOT NULL" +
                " AND error_message != '' ORDER BY completed_at DESC LIMIT %d",
                project, dataset, limit);
            String execSql = String.format(
                "SELECT 'function' AS error_type, app_name, flow_id, run_id," +
                " CONCAT(route,' (status=',CAST(status AS STRING),')') AS message," +
                " timestamp AS occurred_at" +
                " FROM `%s.%s.function_executions` WHERE success=false" +
                " ORDER BY timestamp DESC LIMIT %d",
                project, dataset, limit);
            return Map.of(
                "failed_runs",       DashboardQueryService.query(runSql),
                "failed_executions", DashboardQueryService.query(execSql)
            );
        } else {
            return CsvDashboardService.computeErrors(limit);
        }
    }
}
