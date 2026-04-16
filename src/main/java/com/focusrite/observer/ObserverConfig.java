package com.focusrite.observer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads observer.properties from the directory where the JAR is running.
 * Falls back to sensible defaults if the file is not found.
 *
 * Property file search order:
 *   1. ./observer.properties       (same directory as the JAR / working directory)
 *   2. ~/observer.properties       (user home directory)
 *   3. Built-in defaults
 *
 * This means developers can drop observer.properties next to the JAR and
 * it will be picked up automatically with no command-line arguments needed.
 */
public class ObserverConfig {

    private static final Logger log = LoggerFactory.getLogger(ObserverConfig.class);

    private static final String CONFIG_FILE = "observer.properties";

    private static ObserverConfig instance;
    private final Properties props = new Properties();

    private ObserverConfig() {
        load();
    }

    public static ObserverConfig getInstance() {
        if (instance == null) {
            instance = new ObserverConfig();
        }
        return instance;
    }

    private void load() {
        // Search locations in order
        String[] searchPaths = {
            System.getProperty("user.dir") + File.separator + CONFIG_FILE,
            System.getProperty("user.home") + File.separator + CONFIG_FILE,
        };

        for (String path : searchPaths) {
            File file = new File(path);
            if (file.exists() && file.canRead()) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    props.load(fis);
                    log.info("Loaded configuration from: {}", file.getAbsolutePath());
                    return;
                } catch (IOException e) {
                    log.warn("Could not read {}: {}", path, e.getMessage());
                }
            }
        }

        log.warn("observer.properties not found — using defaults");
        log.warn("Create observer.properties in: {}", System.getProperty("user.dir"));
    }

    public String get(String key, String defaultValue) {
        return props.getProperty(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        String val = props.getProperty(key);
        if (val == null || val.isBlank()) return defaultValue;
        try { return Integer.parseInt(val.trim()); }
        catch (NumberFormatException e) { return defaultValue; }
    }

    public boolean getBool(String key, boolean defaultValue) {
        String val = props.getProperty(key);
        if (val == null || val.isBlank()) return defaultValue;
        return Boolean.parseBoolean(val.trim());
    }

    // ── Typed accessors ───────────────────────────────────────────────────────

    public int     port()               { return getInt( "observer.port",              8086);  }
    public String  dataDir()            { return get(    "observer.data.dir",           "./data"); }
    public int     recentRuns()         { return getInt( "observer.dashboard.recent.runs", 50); }
    public boolean bigQueryEnabled()    { return getBool("observer.bigquery.enabled",   false); }
    public String  bigQueryProject()    { return get(    "observer.bigquery.project.id","");   }
    public String  bigQueryDataset()    { return get(    "observer.bigquery.dataset",   "prices"); }
    public String  bigQueryTableFn()    { return get(    "observer.bigquery.table.function.executions", "function_executions"); }
    public String  bigQueryTableFlow()  { return get(    "observer.bigquery.table.flow.runs",          "flow_runs"); }

    /**
     * Resolves the data directory path and ensures it exists.
     * Supports both absolute and relative paths.
     */
    public Path resolvedDataDir() {
        Path dir = Paths.get(dataDir()).toAbsolutePath().normalize();
        if (!Files.exists(dir)) {
            try {
                Files.createDirectories(dir);
                log.info("Created data directory: {}", dir);
            } catch (IOException e) {
                log.error("Could not create data directory {}: {}", dir, e.getMessage());
            }
        }
        return dir;
    }

    public void logConfig() {
        log.info("─────────────────────────────────────────");
        log.info("Mercury Observer configuration:");
        log.info("  port:        {}", port());
        log.info("  data dir:    {}", resolvedDataDir());
        log.info("  recent runs: {}", recentRuns());
        log.info("  bigquery:    {}", bigQueryEnabled() ? "enabled (project=" + bigQueryProject() + ")" : "disabled");
        log.info("─────────────────────────────────────────");
    }
}
