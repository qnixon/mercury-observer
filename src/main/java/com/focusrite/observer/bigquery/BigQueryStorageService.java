package com.focusrite.observer.bigquery;

import com.focusrite.observer.ObserverConfig;
import com.google.cloud.bigquery.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Optional BigQuery writer — only active when observer.bigquery.enabled=true.
 * Uses Application Default Credentials (GCP VM, gcloud auth, or GOOGLE_APPLICATION_CREDENTIALS).
 */
public class BigQueryStorageService {

    private static final Logger log = LoggerFactory.getLogger(BigQueryStorageService.class);

    private static BigQuery bigquery;
    private static final Object LOCK = new Object();

    public static boolean insert(String table, Map<String, Object> row) {
        try {
            ObserverConfig config = ObserverConfig.getInstance();
            String projectId = config.bigQueryProject();
            String dataset   = config.bigQueryDataset();

            if (projectId == null || projectId.isBlank()) {
                log.warn("BigQuery enabled but observer.bigquery.project.id is not set");
                return false;
            }

            BigQuery bq = getClient();
            InsertAllResponse response = bq.insertAll(
                InsertAllRequest.newBuilder(TableId.of(projectId, dataset, table))
                    .addRow(row)
                    .build()
            );

            if (response.hasErrors()) {
                response.getInsertErrors().forEach((k, v) ->
                    log.error("BQ insert error into {}: {}", table, v));
                return false;
            }
            return true;

        } catch (Exception e) {
            log.error("BigQuery insert failed: {}", e.getMessage());
            return false;
        }
    }

    private static BigQuery getClient() {
        if (bigquery == null) {
            synchronized (LOCK) {
                if (bigquery == null) {
                    bigquery = BigQueryOptions.getDefaultInstance().getService();
                    log.info("BigQuery client initialised");
                }
            }
        }
        return bigquery;
    }
}
