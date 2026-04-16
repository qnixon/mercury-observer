package com.focusrite.observer.dashboard;

import com.focusrite.observer.ObserverConfig;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;

import java.util.List;
import java.util.Map;

@PreLoad(route = "v1.dashboard.stats", instances = 3, isPrivate = false)
public class DashboardStatsFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) throws Exception {
        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            String project = DashboardQueryService.projectId();
            String dataset = DashboardQueryService.dataset();
            String runSql  = String.format(
                "SELECT app_name, COUNT(*) AS total_runs, COUNTIF(success=true) AS successful_runs," +
                " COUNTIF(success=false) AS failed_runs," +
                " ROUND(AVG(duration_ms)/1000.0,1) AS avg_duration_secs," +
                " MAX(completed_at) AS last_run_at," +
                " ROUND(COUNTIF(success=true)*100.0/COUNT(*),1) AS success_rate_pct" +
                " FROM `%s.%s.flow_runs` GROUP BY app_name ORDER BY last_run_at DESC",
                project, dataset);
            String execSql = String.format(
                "SELECT app_name, COUNT(*) AS total_executions," +
                " COUNTIF(success=false) AS failed_executions," +
                " ROUND(AVG(exec_time_ms),1) AS avg_exec_time_ms," +
                " ROUND(COUNTIF(success=true)*100.0/COUNT(*),1) AS success_rate_pct" +
                " FROM `%s.%s.function_executions` GROUP BY app_name ORDER BY app_name",
                project, dataset);
            return Map.of(
                "flow_run_stats",      DashboardQueryService.query(runSql),
                "function_exec_stats", DashboardQueryService.query(execSql)
            );
        } else {
            return CsvDashboardService.computeStats();
        }
    }
}
