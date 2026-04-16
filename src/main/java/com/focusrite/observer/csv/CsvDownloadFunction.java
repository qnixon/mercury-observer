package com.focusrite.observer.csv;

import org.platformlambda.core.annotations.PreLoad;
import org.platformlambda.core.models.TypedLambdaFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class CsvDownloadFunction {

    private static final Logger log = LoggerFactory.getLogger(CsvDownloadFunction.class);

    @PreLoad(route = "v1.csv.download.functions", instances = 3, isPrivate = false)
    public static class FunctionExecutions
            implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {
        @Override
        public Map<String, Object> handleEvent(Map<String, String> headers,
                                                Map<String, Object> input,
                                                int instance) throws Exception {
            return serve(CsvWriterService.FUNCTION_EXECUTIONS_FILE);
        }
    }

    @PreLoad(route = "v1.csv.download.flows", instances = 3, isPrivate = false)
    public static class FlowRuns
            implements TypedLambdaFunction<Map<String, Object>, Map<String, Object>> {
        @Override
        public Map<String, Object> handleEvent(Map<String, String> headers,
                                                Map<String, Object> input,
                                                int instance) throws Exception {
            return serve(CsvWriterService.FLOW_RUNS_FILE);
        }
    }

    private static Map<String, Object> serve(String filename) throws Exception {
        Path file = CsvWriterService.dataDir().resolve(filename);
        if (!Files.exists(file)) {
            return Map.of("status", 404,
                          "body",   "No data yet — trigger a monitored app to generate telemetry");
        }
        String content = Files.readString(file);
        log.info("Serving CSV: {} ({} bytes)", filename, content.length());
        return Map.of(
            "status", 200,
            "output.header.content-type",        "text/csv; charset=utf-8",
            "output.header.content-disposition", "attachment; filename=\"" + filename + "\"",
            "body", content
        );
    }
}
