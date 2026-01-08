package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.dashboard.DashboardGenerator;
import com.mycompany.rtsstand.extractor.Extractor;
import com.mycompany.rtsstand.extractor.microrts.MicroRtsExtractor;
import com.mycompany.rtsstand.extractor.nullengine.NullExtractor;
import com.mycompany.rtsstand.optimizer.ConsoleProgressTracker;
import com.mycompany.rtsstand.optimizer.EvaluationCache;
import com.mycompany.rtsstand.optimizer.Nsga2Config;
import com.mycompany.rtsstand.optimizer.Nsga2Optimizer;
import com.mycompany.rtsstand.optimizer.OptimizationProgressListener;
import com.mycompany.rtsstand.optimizer.ParameterVectorHasher;
import com.mycompany.rtsstand.verifier.Verifier;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;
import com.mycompany.rtsstand.verifier.uppaal.UppaalVerifier;
import com.mycompany.rtsstand.verifier.uppaal.UppaalVerifierConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Полный пайплайн: Extractor → StaticVerifier → (опционально UppaalVerifier) → SelfPlay → NSGA-II → Dashboard.
 *
 * Важно: self-play вызывается только для ok=true по всем Verifier-ам.
 */
public final class PipelineRunner {

    private static final Logger log = LoggerFactory.getLogger(PipelineRunner.class);

    private final Nsga2Optimizer optimizer;
    private final Extractor extractor;
    private final StaticVerifier staticVerifier;
    private final Verifier uppaalVerifierOrNull;
    private final SelfPlayEvaluator selfPlayEvaluator;

    public PipelineRunner() {
        this(new Nsga2Optimizer(),
                new MicroRtsExtractor(),
                new StaticVerifier(),
                null,
                new TournamentSelfPlayEvaluator());
    }

    public PipelineRunner(
            Nsga2Optimizer optimizer,
            Extractor extractor,
            StaticVerifier staticVerifier,
            Verifier uppaalVerifierOrNull,
            SelfPlayEvaluator selfPlayEvaluator
    ) {
        this.optimizer = Objects.requireNonNull(optimizer, "optimizer");
        this.extractor = Objects.requireNonNull(extractor, "extractor");
        this.staticVerifier = Objects.requireNonNull(staticVerifier, "staticVerifier");
        this.uppaalVerifierOrNull = uppaalVerifierOrNull;
        this.selfPlayEvaluator = Objects.requireNonNull(selfPlayEvaluator, "selfPlayEvaluator");
    }

    /**
     * Удобный factory: соберёт зависимости (Extractor + Verifier-ы) из OptimizeSpec.
     */
    public static PipelineRunner fromSpec(OptimizeSpec spec) {
        Objects.requireNonNull(spec, "spec");
        Extractor extractor = createExtractor(spec.engine.engineId);

        StaticVerifier staticVerifier = new StaticVerifier();
        Verifier uppaal = null;
        if (spec.verifier.enableUppaal) {
            // Настраиваем verifyta через System properties для совместимости с UppaalVerifierConfig
            if (spec.verifier.uppaal != null) {
                if (spec.verifier.uppaal.verifytaPath != null) {
                    System.setProperty("uppaal.verifyta", spec.verifier.uppaal.verifytaPath.toString());
                }
                if (spec.verifier.uppaal.uppaalHome != null) {
                    System.setProperty("uppaal.home", spec.verifier.uppaal.uppaalHome.toString());
                }
                System.setProperty("uppaal.timeoutMillis", Long.toString(spec.verifier.uppaal.timeoutMs));
            }
            UppaalVerifierConfig cfg = UppaalVerifierConfig.fromEnvAndProps();
            uppaal = new UppaalVerifier(cfg);
        }

        return new PipelineRunner(new Nsga2Optimizer(), extractor, staticVerifier, uppaal, new TournamentSelfPlayEvaluator());
    }

    public RunArtifacts run(OptimizeSpec spec) throws IOException {
        Objects.requireNonNull(spec, "spec");
        spec.validate();

        String runId = spec.run.runId != null && !spec.run.runId.isBlank()
                ? spec.run.runId
                : DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(":", "-");

        Path runDir = resolveRunDir(spec, runId);
        Files.createDirectories(runDir);
        
        // Настройка логирования в директорию runs/<runId>/logs
        Path logsDir = runDir.resolve("logs");
        Files.createDirectories(logsDir);
        System.setProperty("LOG_DIR", logsDir.toAbsolutePath().toString());
        log.info("Логи будут сохранены в: {}", logsDir.toAbsolutePath());

        Path cacheDir = spec.optimizer.caching.enabled ? resolveCacheDir(spec, runId) : null;
        PersistentEvaluationCache diskCache = cacheDir != null ? new PersistentEvaluationCache(cacheDir) : null;
        if (diskCache != null) diskCache.ensureDirs();

        // run.json
        Map<String, Object> fingerprint = RunFingerprintUtil.computeFingerprint(spec, null, spec.engine.engineId);
        RunWriter.writeRunJson(runDir, Map.of(
                "fingerprint", fingerprint,
                "optimizeSpec", spec,
                "versions", Map.of(
                        "java", System.getProperty("java.version"),
                        "project", "1.0.0-SNAPSHOT"
                )
        ));

        ParameterSchema schema = extractor.extractSchema();

        // NSGA-II config
        int maxEvaluations = spec.optimizer.budget.evaluations != null
                ? spec.optimizer.budget.evaluations
                : spec.optimizer.budget.generations * spec.optimizer.budget.populationSize;

        Nsga2Config nsga2Config = new Nsga2Config(
                spec.run.baseSeed,
                spec.optimizer.budget.populationSize,
                maxEvaluations,
                spec.optimizer.initialization.latinHypercubeInit,
                spec.verifier.enableUppaal
        );

        VerifierReportAccumulator verifierReport = new VerifierReportAccumulator();
        OnlineParetoArchive onlinePareto = new OnlineParetoArchive();
        AtomicInteger selfPlayCalls = new AtomicInteger(0);
        Map<String, SelfPlayEvalResult> selfPlayMem = new LinkedHashMap<>();

        // Внутренний кэш в памяти для одного прогона (MOEA вызывает повторно)
        EvaluationCache memCache = new EvaluationCache();

        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStaticFn = (p, s) -> {
            String key = ParameterVectorHasher.sha256(p);
            verifierReport.onCandidateSeen();
            try {
                if (diskCache != null) {
                    Optional<VerificationResult> cached = diskCache.getVerifyStatic(key);
                    if (cached.isPresent()) return cached.get();
                }
            } catch (IOException e) {
                log.warn("Ошибка чтения кэша static verifier: {}", e.getMessage());
            }

            VerificationResult r;
            if (!spec.verifier.enableStatic) {
                r = new VerificationResult(true, "static-disabled", List.of(), Map.of(), null);
            } else {
                r = staticVerifier.verify(p, s);
            }

            if (!r.ok() && spec.optimizer.constraints.discardInfeasible) {
                verifierReport.onStaticFail(r, "p=" + p.values());
            }

            try {
                if (diskCache != null) diskCache.putVerifyStatic(key, r);
            } catch (IOException e) {
                log.warn("Ошибка записи кэша static verifier: {}", e.getMessage());
            }

            return r;
        };

        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaalFn = null;
        if (spec.verifier.enableUppaal) {
            verifyUppaalFn = (p, s) -> {
                String key = ParameterVectorHasher.sha256(p);
                try {
                    if (diskCache != null) {
                        Optional<VerificationResult> cached = diskCache.getVerifyUppaal(key);
                        if (cached.isPresent()) return cached.get();
                    }
                } catch (IOException e) {
                    log.warn("Ошибка чтения кэша uppaal verifier: {}", e.getMessage());
                }

                if (uppaalVerifierOrNull == null) {
                    return new VerificationResult(false, "uppaal", List.of(), Map.of(), "uppaalVerifier не сконфигурирован");
                }

                EnginePatch patch = extractor.apply(p);
                var model = extractor.buildFormalModel(p, s);
                VerificationResult r = uppaalVerifierOrNull.verify(model, patch);

                if (!r.ok() && spec.optimizer.constraints.discardInfeasible) {
                    verifierReport.onUppaalFail(r, "p=" + p.values());
                }

                try {
                    if (diskCache != null) diskCache.putVerifyUppaal(key, r);
                } catch (IOException e) {
                    log.warn("Ошибка записи кэша uppaal verifier: {}", e.getMessage());
                }
                return r;
            };
        }

        Function<ParameterVector, ObjectiveVector> selfPlayFn = (p) -> {
            String key = ParameterVectorHasher.sha256(p);

            try {
                if (diskCache != null) {
                    Optional<PersistentEvaluationCache.CachedSelfPlay> cached = diskCache.getSelfPlay(key);
                    if (cached.isPresent() && cached.get().objectives() != null) {
                        verifierReport.onPassed();
                        onlinePareto.consider(p, cached.get().objectives());
                        return cached.get().objectives();
                    }
                }
            } catch (IOException e) {
                log.warn("Ошибка чтения кэша selfplay: {}", e.getMessage());
            }

            EnginePatch patch = extractor.apply(p);
            SelfPlayEvalResult eval = selfPlayEvaluator.evaluate(runId, spec.run.baseSeed, patch, p, spec);
            selfPlayCalls.incrementAndGet();
            selfPlayMem.put(key, eval);

            verifierReport.onPassed();
            onlinePareto.consider(p, eval.objectives());

            try {
                if (diskCache != null) {
                    diskCache.putSelfPlay(key, new PersistentEvaluationCache.CachedSelfPlay(
                            eval.objectives(), eval.summary(), eval.matches()
                    ));
                }
            } catch (IOException e) {
                log.warn("Ошибка записи кэша selfplay: {}", e.getMessage());
            }

            // Детальный прогресс-лог в файл (не в консоль)
            double fairness = eval.objectives().values().get(0);
            log.debug("SelfPlay #{}/{}: fairness={} paretoSize={} rejected(static={}, uppaal={})",
                    selfPlayCalls.get(),
                    maxEvaluations,
                    String.format("%.4f", fairness),
                    onlinePareto.size(),
                    verifierReport.toDashboardReport().staticFails(),
                    verifierReport.toDashboardReport().uppaalFails()
            );

            return eval.objectives();
        };

        // Создаём tracker для отслеживания прогресса в реальном времени
        OptimizationProgressListener progressTracker = new ConsoleProgressTracker();
        
        List<ParetoEntry> pareto = optimizer.optimize(
                schema,
                nsga2Config,
                verifyStaticFn,
                verifyUppaalFn,
                selfPlayFn,
                memCache,
                runDir,
                progressTracker
        );

        // verifier_report.json
        RunWriter.writeVerifierReport(runDir, verifierReport.toDashboardReport());

        // summary.json + matches.csv: выбираем лучший по fairness из pareto (если есть) и пытаемся взять его из кэша selfplay
        writeBestSelfPlayArtifacts(runDir, pareto, diskCache, selfPlayMem);

        // dashboard.html
        if (spec.dashboard.enabled) {
            try {
                DashboardGenerator.generate(runDir);
            } catch (IOException e) {
                log.warn("Не удалось создать dashboard: {}", e.getMessage());
            }
        }

        return new RunArtifacts(runId, runDir, pareto);
    }

    private void writeBestSelfPlayArtifacts(
            Path runDir,
            List<ParetoEntry> pareto,
            PersistentEvaluationCache diskCache,
            Map<String, SelfPlayEvalResult> selfPlayMem
    ) throws IOException {
        if (pareto == null || pareto.isEmpty()) return;

        ParetoEntry best = pareto.stream()
                .min(Comparator.comparingDouble(e -> e.objectives().values().get(0)))
                .orElse(null);
        if (best == null) return;

        String key = ParameterVectorHasher.sha256(best.parameters());
        if (diskCache != null) {
            try {
                Optional<PersistentEvaluationCache.CachedSelfPlay> cached = diskCache.getSelfPlay(key);
                if (cached.isPresent()) {
                    var s = cached.get().summary();
                    if (s != null) RunWriter.writeSummary(runDir, s);
                    var m = cached.get().matches();
                    if (m != null && !m.isEmpty()) RunWriter.writeMatchesCsv(runDir, m);
                    return;
                }
            } catch (IOException ignored) {
            }
        }
        if (selfPlayMem != null) {
            SelfPlayEvalResult eval = selfPlayMem.get(key);
            if (eval != null) {
                if (eval.summary() != null) RunWriter.writeSummary(runDir, eval.summary());
                if (eval.matches() != null && !eval.matches().isEmpty()) RunWriter.writeMatchesCsv(runDir, eval.matches());
            }
        }
    }

    private static Path resolveCacheDir(OptimizeSpec spec, String runId) {
        if (spec.optimizer == null || spec.optimizer.caching == null) return null;
        Path raw = spec.optimizer.caching.dir;
        if (raw == null) return null;
        // Разрешаем placeholder ${runId} в пути (для runs/${runId}/cache)
        String s = raw.toString();
        if (s.contains("${runId}")) {
            return Path.of(s.replace("${runId}", runId));
        }
        return raw;
    }

    private static Path resolveRunDir(OptimizeSpec spec, String runId) {
        // Поддержка двух режимов:
        // - run.outDir = runs  -> создаём runs/<runId>
        // - run.outDir = runs/<runId> -> используем как есть
        if (spec.run.outDir != null && spec.run.outDir.getFileName() != null) {
            if (spec.run.outDir.getFileName().toString().equals(runId)) {
                return spec.run.outDir;
            }
        }
        return spec.run.outDir.resolve(runId);
    }

    private static Extractor createExtractor(String engineId) {
        return switch (engineId) {
            case "null-engine" -> new NullExtractor();
            case "microrts" -> new MicroRtsExtractor();
            default -> throw new IllegalArgumentException("Неизвестный engineId для Extractor: " + engineId);
        };
    }
}


