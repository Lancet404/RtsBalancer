package com.mycompany.rtsstand.cli;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Конфигурация приложения из application.properties.
 * Приоритет значений:
 * 1. System properties (-Dключ=значение)
 * 2. Переменные окружения
 * 3. application.properties
 * 4. Значения по умолчанию в коде
 */
public final class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);
    private static final Properties props = new Properties();
    private static volatile boolean loaded = false;

    // Приватный конструктор - utility class
    private AppConfig() {
    }

    /**
     * Загружает application.properties из classpath.
     */
    public static synchronized void load() {
        if (loaded) {
            return;
        }

        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                props.load(input);
                log.debug("Загружен application.properties: {} свойств", props.size());
            } else {
                log.warn("application.properties не найден в classpath, используются дефолтные значения");
            }
        } catch (IOException e) {
            log.warn("Ошибка загрузки application.properties: {}", e.getMessage());
        }

        loaded = true;
    }

    /**
     * Получает значение свойства с учетом приоритета.
     * @param key ключ свойства
     * @param defaultValue значение по умолчанию
     * @return значение свойства
     */
    public static String getProperty(String key, String defaultValue) {
        load();

        // 1. Проверяем System properties
        String value = System.getProperty(key);
        if (value != null) {
            return value;
        }

        // 2. Проверяем переменные окружения (KEY_NAME -> KEY.NAME)
        String envKey = key.toUpperCase().replace('.', '_');
        value = System.getenv(envKey);
        if (value != null) {
            return value;
        }

        // 3. Проверяем application.properties
        value = props.getProperty(key);
        if (value != null) {
            return value;
        }

        // 4. Возвращаем defaultValue
        return defaultValue;
    }

    /**
     * Получает значение как Path.
     */
    public static Path getPath(String key, String defaultValue) {
        String value = getProperty(key, defaultValue);
        return value != null ? Path.of(value) : null;
    }

    /**
     * Получает значение как int.
     */
    public static int getInt(String key, int defaultValue) {
        String value = getProperty(key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("Некорректное целочисленное значение для {}: {}, используется {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    /**
     * Получает значение как boolean.
     */
    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = getProperty(key, null);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    /**
     * Получает значение как long.
     */
    public static long getLong(String key, long defaultValue) {
        String value = getProperty(key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            log.warn("Некорректное значение long для {}: {}, используется {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    // ───────────────────────────────────────────────────────────────────────────
    // Удобные методы для часто используемых свойств
    // ───────────────────────────────────────────────────────────────────────────

    public static Path getOutputDir() {
        return getPath("app.output.dir", "runs");
    }

    public static Path getConfigsDir() {
        return getPath("app.configs.dir", "configs");
    }

    public static Path getDefaultOptimizeConfig() {
        return getPath("optimize.default.config", "configs/optimize-realistic.yaml");
    }

    public static Path getDefaultRunConfig() {
        return getPath("run.default.config", "configs/experiment-microrts.yaml");
    }

    public static int getOptimizerProgressUpdateInterval() {
        return getInt("optimizer.progress.update.interval", 10);
    }

    public static boolean isOptimizerCacheEnabled() {
        return getBoolean("optimizer.cache.enabled", true);
    }

    public static int getSelfPlayDefaultWorkers() {
        return getInt("selfplay.default.workers", 4);
    }

    public static int getSelfPlayDefaultMaxTicks() {
        return getInt("selfplay.default.maxTicks", 8000);
    }

    public static boolean isVerifierStaticEnabled() {
        return getBoolean("verifier.static.enabled", true);
    }

    public static boolean isVerifierUppaalEnabled() {
        return getBoolean("verifier.uppaal.enabled", false);
    }

    public static long getVerifierUppaalTimeout() {
        return getLong("verifier.uppaal.timeout", 90000L);
    }

    public static String getLoggingConsoleLevel() {
        return getProperty("logging.console.level", "WARN");
    }

    public static String getLoggingFileLevel() {
        return getProperty("logging.file.level", "DEBUG");
    }

    public static boolean isDashboardEnabled() {
        return getBoolean("dashboard.enabled", true);
    }

    public static boolean isDashboardAutoOpen() {
        return getBoolean("dashboard.auto.open", false);
    }

    public static int getPerformanceThreadPoolSize() {
        return getInt("performance.thread.pool.size", 8);
    }

    public static boolean isDebugMode() {
        return getBoolean("debug.mode", false);
    }

    public static boolean isVerboseOutput() {
        return getBoolean("verbose.output", false);
    }

    /**
     * Выводит все загруженные свойства (для отладки).
     */
    public static void printAll() {
        load();
        System.out.println("=== Application Properties ===");
        props.forEach((key, value) -> System.out.println(key + " = " + value));
        System.out.println("==============================");
    }
}

