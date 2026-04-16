package com.focusrite.observer.dashboard;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.FieldValueList;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.TableResult;
import com.focusrite.observer.ObserverConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared query helper for dashboard API functions.
 * Executes BigQuery SQL and returns results as List<Map>.
 */
public class DashboardQueryService {

    private static final Logger log = LoggerFactory.getLogger(DashboardQueryService.class);

    public static String projectId() {
        return ObserverConfig.getInstance().bigQueryProject();
    }

    public static String dataset() {
        return ObserverConfig.getInstance().bigQueryDataset();
    }

    public static int queryTimeout() {
        return 30;
    }

    public static List<Map<String, Object>> query(String sql) throws Exception {
        BigQuery bq = com.google.cloud.bigquery.BigQueryOptions.getDefaultInstance().getService();
        QueryJobConfiguration config = QueryJobConfiguration.newBuilder(sql)
                .setUseLegacySql(false)
                .build();

        TableResult result = bq.query(config);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (FieldValueList row : result.iterateAll()) {
            Map<String, Object> map = new HashMap<>();
            result.getSchema().getFields().forEach(field -> {
                String name = field.getName();
                try {
                    var val = row.get(name);
                    if (val.isNull()) {
                        map.put(name, null);
                    } else {
                        switch (field.getType().name()) {
                            case "INTEGER", "INT64" ->
                                map.put(name, val.getLongValue());
                            case "FLOAT", "FLOAT64", "NUMERIC" ->
                                map.put(name, val.getDoubleValue());
                            case "BOOLEAN", "BOOL" ->
                                map.put(name, val.getBooleanValue());
                            default ->
                                map.put(name, val.getStringValue());
                        }
                    }
                } catch (Exception e) {
                    map.put(name, null);
                }
            });
            rows.add(map);
        }
        return rows;
    }
}
