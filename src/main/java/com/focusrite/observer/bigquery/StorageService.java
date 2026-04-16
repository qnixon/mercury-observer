package com.focusrite.observer.bigquery;

import com.focusrite.observer.ObserverConfig;
import com.focusrite.observer.csv.CsvWriterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * Routes telemetry writes to CSV (always) and optionally BigQuery.
 *
 * BigQuery is only attempted when observer.bigquery.enabled=true in
 * observer.properties. If BigQuery is disabled (the default), this class
 * has zero GCP dependencies at runtime.
 */
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);

    /**
     * Write a function execution event to all configured destinations.
     * Returns true if at least one destination succeeded.
     */
    public static boolean writeFunctionExecution(Map<String, Object> row) {
        boolean csvOk = CsvWriterService.appendFunctionExecution(List.of(
            row.getOrDefault("app_name",      ""),
            row.getOrDefault("flow_id",        ""),
            row.getOrDefault("run_id",         ""),
            row.getOrDefault("route",          ""),
            String.format("%.2f", toDouble(row.get("exec_time_ms"))),
            String.format("%.2f", toDouble(row.get("round_trip_ms"))),
            row.getOrDefault("success",        ""),
            row.getOrDefault("status",         ""),
            row.getOrDefault("trace_id",       ""),
            row.getOrDefault("timestamp",      ""),
            row.getOrDefault("extra",          "{}")
        ));

        boolean bqOk = true;
        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            bqOk = BigQueryStorageService.insert(
                    ObserverConfig.getInstance().bigQueryTableFn(), row);
        }

        return csvOk && bqOk;
    }

    /**
     * Write a flow run event to all configured destinations.
     */
    public static boolean writeFlowRun(Map<String, Object> row) {
        boolean csvOk = CsvWriterService.appendFlowRun(List.of(
            row.getOrDefault("app_name",        ""),
            row.getOrDefault("flow_id",          ""),
            row.getOrDefault("run_id",           ""),
            row.getOrDefault("started_at",       ""),
            row.getOrDefault("completed_at",     ""),
            row.getOrDefault("duration_ms",      0),
            row.getOrDefault("tasks_total",      0),
            row.getOrDefault("tasks_succeeded",  0),
            row.getOrDefault("tasks_failed",     0),
            row.getOrDefault("trigger",          ""),
            row.getOrDefault("success",          ""),
            row.getOrDefault("error_message",    ""),
            row.getOrDefault("recorded_at",      "")
        ));

        boolean bqOk = true;
        if (ObserverConfig.getInstance().bigQueryEnabled()) {
            bqOk = BigQueryStorageService.insert(
                    ObserverConfig.getInstance().bigQueryTableFlow(), row);
        }

        return csvOk && bqOk;
    }

    private static double toDouble(Object v) {
        if (v == null) return 0.0;
        try { return Double.parseDouble(v.toString()); }
        catch (NumberFormatException e) { return 0.0; }
    }
}
