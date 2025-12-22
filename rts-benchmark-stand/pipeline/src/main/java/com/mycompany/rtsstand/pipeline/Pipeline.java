package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.extractor.Extractor;
import com.mycompany.rtsstand.optimizer.ObjectiveEvaluator;
import com.mycompany.rtsstand.optimizer.ParetoArchive;
import com.mycompany.rtsstand.verifier.Verifier;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Минимальная склейка Extractor -> Verifier -> SelfPlay/ObjectiveEvaluator -> Optimizer.
 */
public final class Pipeline {

    private final Extractor extractor;
    private final Verifier uppaalVerifier;
    private final ObjectiveEvaluator objectiveEvaluator;
    private final StaticVerifier staticVerifier;

    public Pipeline(Extractor extractor, Verifier verifier, ObjectiveEvaluator objectiveEvaluator) {
        this.extractor = extractor;
        this.uppaalVerifier = verifier;
        this.objectiveEvaluator = objectiveEvaluator;
        this.staticVerifier = null;
    }

    public Pipeline(Extractor extractor, Verifier uppaalVerifier, ObjectiveEvaluator objectiveEvaluator, StaticVerifier staticVerifier) {
        this.extractor = extractor;
        this.uppaalVerifier = uppaalVerifier;
        this.objectiveEvaluator = objectiveEvaluator;
        this.staticVerifier = staticVerifier;
    }

    /**
     * Минимальный единичный прогон: 1 кандидат -> 1 ParetoEntry -> запись в runs/.
     */
    public Path runOnce(ParameterVector candidate, Path runsDir) throws IOException {
        ParameterSchema schema = extractor.extractSchema();
        // 1) Быстрый статический пред-фильтр (без UPPAAL и без self-play).
        if (staticVerifier != null) {
            VerificationResult staticResult = staticVerifier.verify(candidate, schema);
            if (!staticResult.ok()) {
                var entry = new ParetoEntry(
                        candidate,
                        null,
                        staticResult,
                        Map.of(
                                "engineId", extractor.engineId(),
                                "ts", Instant.now().toString(),
                                "filteredBy", "static"
                        )
                );

                var runId = Instant.now().toString().replace(":", "-");
                Path runPath = runsDir.resolve(runId + "_pipeline-static-reject");
                RunWriter.writeJson(runPath.resolve("schema.json"), schema);
                RunWriter.writeJson(runPath.resolve("candidate.json"), candidate);
                RunWriter.writeJson(runPath.resolve("entry.json"), entry);
                return runPath;
            }
        }

        // 2) Дальше — патч, модель и model checking (UPPAAL/др.).
        var patch = extractor.apply(candidate);

        // Заглушка: формальную модель пока собираем из schema + метаданных.
        var model = new FormalModelBundle(
                "formal-model-stub",
                schema,
                Map.of("engineId", extractor.engineId())
        );

        var verification = uppaalVerifier.verify(model, patch);
        var objectives = objectiveEvaluator.evaluate(candidate);

        var entry = new ParetoEntry(
                candidate,
                objectives,
                verification,
                Map.of(
                        "engineId", extractor.engineId(),
                        "ts", Instant.now().toString()
                )
        );

        var runId = Instant.now().toString().replace(":", "-");
        Path runPath = runsDir.resolve(runId + "_pipeline-stub");

        RunWriter.writeJson(runPath.resolve("schema.json"), schema);
        RunWriter.writeJson(runPath.resolve("candidate.json"), candidate);
        RunWriter.writeJson(runPath.resolve("entry.json"), entry);

        return runPath;
    }

    /**
     * Заглушка "оптимизации": прогоняем набор кандидатов и формируем ParetoArchive.
     */
    public ParetoArchive runCandidates(List<ParameterVector> candidates, Path runsDir) throws IOException {
        ParetoArchive archive = new ParetoArchive();
        if (candidates == null) candidates = List.of();

        List<ParetoEntry> evaluated = new ArrayList<>();
        for (ParameterVector p : candidates) {
            Path runPath = runOnce(p, runsDir);
            // readback не делаем: считаем, что если дошли до self-play, то objectives != null.
            // Поэтому ниже делаем повторную оценку только для прошедших пред-фильтр.
            // (в реальной реализации лучше возвращать структурированный результат).

            // Если есть staticVerifier, он уже написал "reject" и вернул путь; определим по суффиксу.
            if (runPath.getFileName().toString().endsWith("_pipeline-static-reject")) {
                continue;
            }

            ObjectiveVector objectives = objectiveEvaluator.evaluate(p);
            evaluated.add(new ParetoEntry(
                    p,
                    objectives,
                    null,
                    Map.of("source", "pipeline")
            ));
        }

        for (ParetoEntry e : evaluated) {
            archive.add(e);
        }

        RunWriter.writeJson(runsDir.resolve("latest-archive.json"), archive.entries());
        return archive;
    }
}


