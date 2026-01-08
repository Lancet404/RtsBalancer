package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.extractor.Extractor;
import com.mycompany.rtsstand.optimizer.EvaluationCache;
import com.mycompany.rtsstand.optimizer.Nsga2Config;
import com.mycompany.rtsstand.optimizer.Nsga2Optimizer;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.verifier.Verifier;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;
import com.mycompany.rtsstand.dashboard.DashboardGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Pipeline оптимизации: Extractor -> StaticVerifier -> (опционально) UPPAAL -> SelfPlay -> NSGA-II.
 *
 * Гарантия: SelfPlay вызывается только если ok=true по всем верификаторам.
 */
public final class OptimizationPipeline {

    private final Extractor extractor;
    private final StaticVerifier staticVerifier;
    private final Verifier uppaalVerifierOrNull;
    private final SelfPlayRunner selfPlay;
    private final Nsga2Optimizer optimizer;
    private final EvaluationCache cache;

    public OptimizationPipeline(
            Extractor extractor,
            StaticVerifier staticVerifier,
            Verifier uppaalVerifierOrNull,
            SelfPlayRunner selfPlay
    ) {
        this(extractor, staticVerifier, uppaalVerifierOrNull, selfPlay, new Nsga2Optimizer(), new EvaluationCache());
    }

    public OptimizationPipeline(
            Extractor extractor,
            StaticVerifier staticVerifier,
            Verifier uppaalVerifierOrNull,
            SelfPlayRunner selfPlay,
            Nsga2Optimizer optimizer,
            EvaluationCache cache
    ) {
        this.extractor = Objects.requireNonNull(extractor, "extractor");
        this.staticVerifier = Objects.requireNonNull(staticVerifier, "staticVerifier");
        this.uppaalVerifierOrNull = uppaalVerifierOrNull;
        this.selfPlay = Objects.requireNonNull(selfPlay, "selfPlay");
        this.optimizer = Objects.requireNonNull(optimizer, "optimizer");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /**
     * Запускает NSGA-II и сохраняет pareto.json/pareto.csv в runs/<runId>/.
     *
     * @return путь runs/<runId>
     */
    public Path run(Nsga2Config config, Path runsDir) throws IOException {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(runsDir, "runsDir");

        ParameterSchema schema = extractor.extractSchema();

        var runId = Instant.now().toString().replace(":", "-") + "_nsga2";
        Path outDir = runsDir.resolve(runId);

        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStatic =
                (p, s) -> staticVerifier.verify(p, s);

        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaal = null;
        if (config.enableUppaalVerifier()) {
            verifyUppaal = (p, s) -> {
                if (uppaalVerifierOrNull == null) {
                    throw new IllegalStateException("enableUppaalVerifier=true, но uppaalVerifierOrNull=null");
                }
                var patch = extractor.apply(p);
                var model = extractor.buildFormalModel(p, s);
                return uppaalVerifierOrNull.verify(model, patch);
            };
        }

        optimizer.optimize(
                schema,
                config,
                verifyStatic,
                verifyUppaal,
                selfPlay::evaluate,
                cache,
                outDir,
                null  // без отслеживания прогресса в этом старом API
        );

        // Генерируем dashboard
        try {
            DashboardGenerator.generate(outDir);
        } catch (IOException e) {
            // Логируем ошибку, но не прерываем pipeline
            System.err.println("Не удалось создать dashboard: " + e.getMessage());
        }

        return outDir;
    }
}


