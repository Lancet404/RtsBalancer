package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.extractor.Extractor;
import com.mycompany.rtsstand.optimizer.ObjectiveEvaluator;
import com.mycompany.rtsstand.optimizer.ParetoArchive;
import com.mycompany.rtsstand.verifier.Verifier;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Минимальная склейка Extractor -> Verifier -> SelfPlay/ObjectiveEvaluator -> Optimizer.
 */
public final class Pipeline {

    private final Extractor extractor;
    private final Verifier verifier;
    private final ObjectiveEvaluator objectiveEvaluator;

    public Pipeline(Extractor extractor, Verifier verifier, ObjectiveEvaluator objectiveEvaluator) {
        this.extractor = extractor;
        this.verifier = verifier;
        this.objectiveEvaluator = objectiveEvaluator;
    }

    /**
     * Минимальный единичный прогон: 1 кандидат -> 1 ParetoEntry -> запись в runs/.
     */
    public Path runOnce(ParameterVector candidate, Path runsDir) throws IOException {
        ParameterSchema schema = extractor.extractSchema();
        var patch = extractor.apply(candidate);

        // Заглушка: формальную модель пока собираем из schema + метаданных.
        var model = new FormalModelBundle(
                "formal-model-stub",
                schema,
                Map.of("engineId", extractor.engineId())
        );

        var verification = verifier.verify(model, patch);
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
        for (ParameterVector p : candidates) {
            var runPath = runOnce(p, runsDir);
            // Пишем архив в конце — чтобы не усложнять.
            // runPath здесь пока не используется, но пригодится для ссылок на артефакты.
        }

        // Простая реализация архива поверх evaluator: переиспользуем optimizer-слой.
        // (здесь пока нет связи с verification — это будет расширение).
        for (ParameterVector p : candidates) {
            archive.add(new ParetoEntry(
                    p,
                    objectiveEvaluator.evaluate(p),
                    null,
                    Map.of("source", "pipeline")
            ));
        }

        RunWriter.writeJson(runsDir.resolve("latest-archive.json"), archive.entries());
        return archive;
    }
}


