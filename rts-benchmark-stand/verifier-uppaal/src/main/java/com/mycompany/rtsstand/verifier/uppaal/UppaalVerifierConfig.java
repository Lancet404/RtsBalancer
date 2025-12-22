package com.mycompany.rtsstand.verifier.uppaal;

import java.nio.file.Path;
import java.time.Duration;

/**
 * Конфигурация запуска UPPAAL verifyta.
 *
 * Источники конфигурации:
 * - явные параметры конструктора
 * - либо env UPPAAL_HOME
 * - либо системные свойства: uppaal.home / uppaal.verifyta / uppaal.timeoutMillis / uppaal.maxOutputBytes
 */
public record UppaalVerifierConfig(
        Path verifytaPath,
        Duration timeout,
        int maxOutputBytes
) {

    public static UppaalVerifierConfig fromEnvAndProps() {
        Path verifyta = UppaalHomeResolver.resolveVerifytaPath(
                System.getProperty("uppaal.verifyta"),
                System.getProperty("uppaal.home"),
                System.getenv("UPPAAL_HOME")
        );

        long timeoutMillis = parseLongOrDefault(System.getProperty("uppaal.timeoutMillis"), 30_000L);
        int maxOutput = (int) parseLongOrDefault(System.getProperty("uppaal.maxOutputBytes"), 1_000_000L);

        return new UppaalVerifierConfig(verifyta, Duration.ofMillis(timeoutMillis), maxOutput);
    }

    private static long parseLongOrDefault(String raw, long def) {
        if (raw == null || raw.isBlank()) return def;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}


