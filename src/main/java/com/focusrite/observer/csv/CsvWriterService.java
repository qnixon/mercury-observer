package com.focusrite.observer.csv;

import com.focusrite.observer.ObserverConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe append-only CSV writer.
 * Data directory is read from observer.properties (observer.data.dir).
 * Creates the directory and writes a header row on first write per file.
 */
public class CsvWriterService {

    private static final Logger log = LoggerFactory.getLogger(CsvWriterService.class);

    public static final String FUNCTION_EXECUTIONS_FILE = "function_executions.csv";
    public static final String FLOW_RUNS_FILE           = "flow_runs.csv";

    public static final List<String> FUNCTION_EXECUTIONS_HEADERS = List.of(
        "app_name", "flow_id", "run_id", "route",
        "exec_time_ms", "round_trip_ms", "success", "status",
        "trace_id", "timestamp", "extra"
    );

    public static final List<String> FLOW_RUNS_HEADERS = List.of(
        "app_name", "flow_id", "run_id",
        "started_at", "completed_at", "duration_ms",
        "tasks_total", "tasks_succeeded", "tasks_failed",
        "trigger", "success", "error_message", "recorded_at"
    );

    private static final ReentrantLock FUNCTION_LOCK = new ReentrantLock();
    private static final ReentrantLock FLOW_LOCK     = new ReentrantLock();

    public static boolean appendFunctionExecution(List<Object> values) {
        return append(FUNCTION_EXECUTIONS_FILE, FUNCTION_EXECUTIONS_HEADERS,
                      values, FUNCTION_LOCK);
    }

    public static boolean appendFlowRun(List<Object> values) {
        return append(FLOW_RUNS_FILE, FLOW_RUNS_HEADERS, values, FLOW_LOCK);
    }

    public static Path dataDir() {
        return ObserverConfig.getInstance().resolvedDataDir();
    }

    private static boolean append(String filename,
                                   List<String> headers,
                                   List<Object> values,
                                   ReentrantLock lock) {
        lock.lock();
        try {
            Path dir  = dataDir();
            Path file = dir.resolve(filename);

            boolean isNew = !Files.exists(file);

            try (BufferedWriter writer = new BufferedWriter(
                    new FileWriter(file.toFile(), true))) {

                if (isNew) {
                    writer.write(toCsvRow(headers));
                    writer.newLine();
                    log.info("Created CSV: {}", file);
                }

                writer.write(toCsvRow(values));
                writer.newLine();
            }

            return true;

        } catch (IOException e) {
            log.error("CSV write failed for {}: {}", filename, e.getMessage());
            return false;
        } finally {
            lock.unlock();
        }
    }

    static String toCsvRow(List<?> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sb.append(',');
            Object val = values.get(i);
            if (val != null) {
                String s = val.toString();
                if (s.contains(",") || s.contains("\"")
                        || s.contains("\n") || s.contains("\r")) {
                    sb.append('"');
                    sb.append(s.replace("\"", "\"\""));
                    sb.append('"');
                } else {
                    sb.append(s);
                }
            }
        }
        return sb.toString();
    }
}
