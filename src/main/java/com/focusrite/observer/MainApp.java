package com.focusrite.observer;

import org.platformlambda.core.annotations.MainApplication;
import org.platformlambda.core.models.EntryPoint;
import org.platformlambda.core.system.AutoStart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@MainApplication
public class MainApp implements EntryPoint {

    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    public static void main(String[] args) {
        // Read observer.properties before Mercury starts so the port is available
        ObserverConfig config = ObserverConfig.getInstance();

        // Set the Mercury REST server port from observer.properties
        System.setProperty("rest.server.port", String.valueOf(config.port()));

        AutoStart.main(args);
    }

    @Override
    public void start(String[] args) {
        ObserverConfig config = ObserverConfig.getInstance();
        config.logConfig();

        log.info("Mercury Observer ready on port {}", config.port());
        log.info("Dashboard:  http://localhost:{}/dashboard", config.port());
        log.info("Health:     http://localhost:{}/api/health", config.port());
        log.info("Telemetry:  POST http://localhost:{}/api/telemetry/function", config.port());
        log.info("            POST http://localhost:{}/api/telemetry/flow", config.port());
        log.info("CSV status: http://localhost:{}/api/csv/status", config.port());
        log.info("CSV files:  {}", config.resolvedDataDir());
        if (config.bigQueryEnabled()) {
            log.info("BigQuery:   enabled — project={} dataset={}",
                    config.bigQueryProject(), config.bigQueryDataset());
        } else {
            log.info("BigQuery:   disabled (CSV only)");
        }
    }
}
