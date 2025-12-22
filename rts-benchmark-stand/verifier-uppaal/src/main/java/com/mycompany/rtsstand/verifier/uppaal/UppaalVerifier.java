package com.mycompany.rtsstand.verifier.uppaal;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.balance.ir.Violation;
import com.mycompany.rtsstand.verifier.Verifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Формальный backend Verifier: запуск UPPAAL verifyta через ProcessBuilder и парсинг результата.
 *
 * Ожидаемые артефакты в {@link FormalModelBundle#artifacts()}:
 * - model.xml
 * - queries.q
 */
public final class UppaalVerifier implements Verifier {

    private static final Logger log = LoggerFactory.getLogger(UppaalVerifier.class);

    public static final String ARTIFACT_MODEL_XML = "model.xml";
    public static final String ARTIFACT_QUERIES_Q = "queries.q";

    private final UppaalVerifierConfig config;

    public UppaalVerifier() {
        this(UppaalVerifierConfig.fromEnvAndProps());
    }

    public UppaalVerifier(UppaalVerifierConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public VerificationResult verify(FormalModelBundle model, EnginePatch patch) {
        Objects.requireNonNull(model, "model");

        Path verifyta = config.verifytaPath();
        if (verifyta == null) {
            return failWithError("UPPAAL verifyta не настроен: укажите env UPPAAL_HOME либо -Duppaal.verifyta=/path/to/verifyta");
        }

        String modelXml = model.artifacts() != null ? model.artifacts().get(ARTIFACT_MODEL_XML) : null;
        String queriesQ = model.artifacts() != null ? model.artifacts().get(ARTIFACT_QUERIES_Q) : null;
        if (modelXml == null || modelXml.isBlank()) {
            return failWithError("FormalModelBundle.artifacts не содержит '%s'".formatted(ARTIFACT_MODEL_XML));
        }
        if (queriesQ == null || queriesQ.isBlank()) {
            return failWithError("FormalModelBundle.artifacts не содержит '%s'".formatted(ARTIFACT_QUERIES_Q));
        }

        List<UppaalQuery> queries = UppaalQueriesParser.parse(queriesQ);

        long startNanos = System.nanoTime();
        Path tmpDir = null;
        try {
            tmpDir = Files.createTempDirectory("uppaal-");
            Path modelFile = tmpDir.resolve("model.xml");
            Path queryFile = tmpDir.resolve("queries.q");
            Files.writeString(modelFile, modelXml, StandardCharsets.UTF_8);
            Files.writeString(queryFile, queriesQ, StandardCharsets.UTF_8);

            ProcessBuilder pb = new ProcessBuilder(
                    verifyta.toString(),
                    modelFile.toString(),
                    queryFile.toString()
            );
            pb.redirectErrorStream(true);

            Process p = pb.start();

            boolean finished = p.waitFor(config.timeout().toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                p.destroyForcibly();
                return failWithError("UPPAAL verifyta: timeout %s".formatted(fmtDuration(config.timeout())));
            }

            int exit = p.exitValue();
            String stdout = BoundedOutputReader.readToString(p.getInputStream(), config.maxOutputBytes());

            long tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            Map<String, Double> metrics = new LinkedHashMap<>();
            metrics.put("uppaal.exitCode", (double) exit);
            metrics.put("uppaal.timeMs", (double) tookMs);
            metrics.put("uppaal.queries", (double) queries.size());

            if (exit != 0) {
                String excerpt = stdout.length() > 2000 ? stdout.substring(0, 2000) + "..." : stdout;
                return new VerificationResult(false, "uppaal", List.of(), metrics,
                        "UPPAAL verifyta завершился с кодом %d. Output: %s".formatted(exit, excerpt));
            }

            var parsed = UppaalVerifytaOutputParser.parse(stdout, queries);
            if (!parsed.ok()) {
                String excerpt = stdout.length() > 2000 ? stdout.substring(0, 2000) + "..." : stdout;
                return new VerificationResult(false, "uppaal", List.of(), metrics,
                        "Ошибка парсинга вывода verifyta: %s. Output: %s".formatted(parsed.error(), excerpt));
            }

            if (parsed.failures().isEmpty()) {
                return new VerificationResult(true, "uppaal", List.of(), metrics, null);
            }

            List<Violation> failed = new ArrayList<>();
            for (var f : parsed.failures()) {
                failed.add(new Violation(
                        f.query().id(),
                        "Формула: %s; Причина: %s".formatted(f.query().formula(), f.reason())
                ));
            }

            return new VerificationResult(false, "uppaal", List.copyOf(failed), metrics, null);
        } catch (IOException e) {
            log.warn("Ошибка запуска UPPAAL verifyta: {}", e.getMessage());
            return failWithError("Ошибка запуска UPPAAL verifyta: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failWithError("UPPAAL verifyta: interrupted");
        } finally {
            if (tmpDir != null) {
                try {
                    deleteRecursively(tmpDir);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static VerificationResult failWithError(String error) {
        return new VerificationResult(false, "uppaal", List.of(), Map.of(), error);
    }

    private static String fmtDuration(Duration d) {
        if (d == null) return "null";
        long ms = d.toMillis();
        if (ms < 1000) return ms + "ms";
        return (ms / 1000.0) + "s";
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var s = Files.walk(dir)) {
            s.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }
}


