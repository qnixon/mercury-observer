package com.focusrite.observer.csv;

import com.focusrite.observer.ObserverConfig;
import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@PreLoad(route = "v1.csv.status", instances = 3, isPrivate = false)
public class CsvStatusFunction
        implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(CsvStatusFunction.class);

    @Override
    public Map<String, Object> handleEvent(Map<String, String> headers,
                                            Map<String, Object> input,
                                            int instance) {

        Path dataDir = CsvWriterService.dataDir();

        return Map.of(
            "data_directory",      dataDir.toString(),
            "function_executions", fileInfo(dataDir, CsvWriterService.FUNCTION_EXECUTIONS_FILE),
            "flow_runs",           fileInfo(dataDir, CsvWriterService.FLOW_RUNS_FILE),
            "bigquery_enabled",    ObserverConfig.getInstance().bigQueryEnabled()
        );
    }

    private Map<String, Object> fileInfo(Path dataDir, String filename) {
        Path file = dataDir.resolve(filename);
        Map<String, Object> info = new HashMap<>();
        info.put("filename", filename);
        info.put("path",     file.toString());

        if (!Files.exists(file)) {
            info.put("exists",        false);
            info.put("size_bytes",    0);
            info.put("row_count",     0);
            info.put("last_modified", null);
            return info;
        }

        try {
            BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
            long lines = Files.lines(file).count();
            info.put("exists",        true);
            info.put("size_bytes",    attrs.size());
            info.put("row_count",     Math.max(0, lines - 1));
            info.put("last_modified", DateTimeFormatter.ISO_INSTANT
                    .format(Instant.ofEpochMilli(attrs.lastModifiedTime().toMillis())
                    .atOffset(ZoneOffset.UTC)));
            info.put("download_url",  "/api/csv/" +
                    (filename.contains("function") ? "function-executions" : "flow-runs"));
        } catch (IOException e) {
            log.error("Could not stat {}: {}", filename, e.getMessage());
            info.put("exists", true);
            info.put("error",  e.getMessage());
        }

        return info;
    }
}
