package com.focusrite.observer.dashboard;

import com.focusrite.observer.csv.CsvWriterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Reads telemetry data directly from CSV files for the dashboard.
 * Works without any BigQuery or GCP dependency.
 * Used by all dashboard API endpoints when BigQuery is disabled (the default).
 */
public class CsvDashboardService {

    private static final Logger log = LoggerFactory.getLogger(CsvDashboardService.class);

    // ── Read CSV files ────────────────────────────────────────────────────────

    public static List<Map<String, Object>> readFlowRuns(int limit, String appFilter) {
        return readCsv(CsvWriterService.FLOW_RUNS_FILE,
                CsvWriterService.FLOW_RUNS_HEADERS, limit, appFilter);
    }

    public static List<Map<String, Object>> readFunctionExecutions(int limit,
                                                                     String appFilter,
                                                                     String runIdFilter) {
        List<Map<String, Object>> rows = readCsv(
                CsvWriterService.FUNCTION_EXECUTIONS_FILE,
                CsvWriterService.FUNCTION_EXECUTIONS_HEADERS,
                limit * 10, null);  // read more, filter below

        return rows.stream()
            .filter(r -> appFilter == null || appFilter.equals(r.get("app_name")))
            .filter(r -> runIdFilter == null || runIdFilter.equals(r.get("run_id")))
            .limit(limit)
            .collect(Collectors.toList());
    }

    // ── Stats computed from CSV ───────────────────────────────────────────────

    public static Map<String, Object> computeStats() {
        List<Map<String, Object>> runs  = readCsv(CsvWriterService.FLOW_RUNS_FILE,
                CsvWriterService.FLOW_RUNS_HEADERS, Integer.MAX_VALUE, null);
        List<Map<String, Object>> execs = readCsv(CsvWriterService.FUNCTION_EXECUTIONS_FILE,
                CsvWriterService.FUNCTION_EXECUTIONS_HEADERS, Integer.MAX_VALUE, null);

        // Group runs by app
        Map<String, List<Map<String, Object>>> runsByApp  = groupBy(runs,  "app_name");
        Map<String, List<Map<String, Object>>> execsByApp = groupBy(execs, "app_name");

        List<Map<String, Object>> runStats  = new ArrayList<>();
        List<Map<String, Object>> execStats = new ArrayList<>();

        runsByApp.forEach((app, appRuns) -> {
            long total      = appRuns.size();
            long succeeded  = appRuns.stream().filter(r -> "true".equals(r.get("success"))).count();
            long failed     = total - succeeded;
            double successPct = total > 0 ? Math.round(succeeded * 1000.0 / total) / 10.0 : 0.0;
            double avgDurSecs = appRuns.stream()
                    .mapToLong(r -> toLong(r.get("duration_ms")))
                    .average().orElse(0) / 1000.0;
            String lastRun  = appRuns.stream()
                    .map(r -> r.get("completed_at"))
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .max(String::compareTo).orElse("—");

            Map<String, Object> stat = new LinkedHashMap<>();
            stat.put("app_name",         app);
            stat.put("total_runs",       total);
            stat.put("successful_runs",  succeeded);
            stat.put("failed_runs",      failed);
            stat.put("success_rate_pct", successPct);
            stat.put("avg_duration_secs",Math.round(avgDurSecs * 10.0) / 10.0);
            stat.put("last_run_at",      lastRun);
            runStats.add(stat);
        });

        execsByApp.forEach((app, appExecs) -> {
            long total     = appExecs.size();
            long failed    = appExecs.stream().filter(r -> "false".equals(r.get("success"))).count();
            double successPct = total > 0 ? Math.round((total-failed) * 1000.0 / total) / 10.0 : 0.0;
            double avgExecMs  = appExecs.stream()
                    .mapToDouble(r -> toDouble(r.get("exec_time_ms")))
                    .average().orElse(0);

            Map<String, Object> stat = new LinkedHashMap<>();
            stat.put("app_name",         app);
            stat.put("total_executions", total);
            stat.put("failed_executions",failed);
            stat.put("success_rate_pct", successPct);
            stat.put("avg_exec_time_ms", Math.round(avgExecMs * 10.0) / 10.0);
            execStats.add(stat);
        });

        // Sort by app name
        runStats.sort(Comparator.comparing(m -> m.get("app_name").toString()));
        execStats.sort(Comparator.comparing(m -> m.get("app_name").toString()));

        return Map.of("flow_run_stats", runStats, "function_exec_stats", execStats);
    }

    public static Map<String, Object> computeErrors(int limit) {
        List<Map<String, Object>> runs  = readCsv(CsvWriterService.FLOW_RUNS_FILE,
                CsvWriterService.FLOW_RUNS_HEADERS, Integer.MAX_VALUE, null);
        List<Map<String, Object>> execs = readCsv(CsvWriterService.FUNCTION_EXECUTIONS_FILE,
                CsvWriterService.FUNCTION_EXECUTIONS_HEADERS, Integer.MAX_VALUE, null);

        List<Map<String, Object>> failedRuns = runs.stream()
            .filter(r -> "false".equals(r.get("success")))
            .map(r -> {
                Map<String, Object> e = new LinkedHashMap<>(r);
                e.put("error_type",  "flow_run");
                e.put("message",     r.getOrDefault("error_message", ""));
                e.put("occurred_at", r.getOrDefault("completed_at",  ""));
                return e;
            })
            .sorted(Comparator.comparing(
                    r -> r.getOrDefault("occurred_at", "").toString(),
                    Comparator.reverseOrder()))
            .limit(limit)
            .collect(Collectors.toList());

        List<Map<String, Object>> failedExecs = execs.stream()
            .filter(r -> "false".equals(r.get("success")))
            .map(r -> {
                Map<String, Object> e = new LinkedHashMap<>(r);
                e.put("error_type",  "function");
                e.put("message",     r.getOrDefault("route", "") + " (status=" + r.getOrDefault("status","") + ")");
                e.put("occurred_at", r.getOrDefault("timestamp", ""));
                return e;
            })
            .sorted(Comparator.comparing(
                    r -> r.getOrDefault("occurred_at", "").toString(),
                    Comparator.reverseOrder()))
            .limit(limit)
            .collect(Collectors.toList());

        return Map.of("failed_runs", failedRuns, "failed_executions", failedExecs);
    }

    // ── CSV reader ────────────────────────────────────────────────────────────

    private static List<Map<String, Object>> readCsv(String filename,
                                                       List<String> headers,
                                                       int limit,
                                                       String appFilter) {
        Path file = CsvWriterService.dataDir().resolve(filename);
        if (!Files.exists(file)) return List.of();

        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<String> lines = Files.readAllLines(file);
            if (lines.size() < 2) return List.of(); // header only or empty

            // Parse header row from file (in case order ever changes)
            String[] fileHeaders = parseCsvRow(lines.get(0));

            // Read data rows in reverse (newest first)
            for (int i = lines.size() - 1; i >= 1; i--) {
                if (result.size() >= limit) break;
                String line = lines.get(i).trim();
                if (line.isEmpty()) continue;

                String[] values = parseCsvRow(line);
                Map<String, Object> row = new LinkedHashMap<>();
                for (int j = 0; j < fileHeaders.length && j < values.length; j++) {
                    row.put(fileHeaders[j], values[j]);
                }

                if (appFilter != null && !appFilter.equals(row.get("app_name"))) continue;
                result.add(row);
            }
        } catch (IOException e) {
            log.error("Could not read {}: {}", filename, e.getMessage());
        }
        return result;
    }

    /**
     * Parses one RFC 4180 CSV row into an array of field values.
     * Handles quoted fields containing commas and escaped quotes.
     */
    static String[] parseCsvRow(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder sb    = new StringBuilder();
        boolean inQuotes    = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++; // skip escaped quote
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(sb.toString());
                    sb.setLength(0);
                } else {
                    sb.append(c);
                }
            }
        }
        fields.add(sb.toString());
        return fields.toArray(new String[0]);
    }

    private static Map<String, List<Map<String, Object>>> groupBy(
            List<Map<String, Object>> rows, String key) {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String k = row.getOrDefault(key, "unknown").toString();
            result.computeIfAbsent(k, x -> new ArrayList<>()).add(row);
        }
        return result;
    }

    private static long   toLong(Object v)   { try { return v!=null?Long.parseLong(v.toString()):0L; } catch(Exception e){return 0L;} }
    private static double toDouble(Object v) { try { return v!=null?Double.parseDouble(v.toString()):0.0; } catch(Exception e){return 0.0;} }
}
