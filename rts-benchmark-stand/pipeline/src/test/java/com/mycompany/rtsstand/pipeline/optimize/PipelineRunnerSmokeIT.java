package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.extractor.nullengine.NullExtractor;
import com.mycompany.rtsstand.optimizer.Nsga2Optimizer;
import com.mycompany.rtsstand.verifier.Verifier;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke-test (профиль it): прогон полного пайплайна на NullEngine.
 *
 * Условия:
 * - Проверяем, что создаются run.json, pareto.json, dashboard.html.
 * - Проверяем, что SelfPlay НЕ вызывается для кандидатов, где uppaalVerifier вернул ok=false.
 */
@Tag("it")
class PipelineRunnerSmokeIT {

    @Test
    @Timeout(30)
    void smoke_pipeline_createsArtifacts_andDoesNotCallSelfPlayOnVerifierFail() throws Exception {
        Path outBase = Files.createTempDirectory("runs-it-");
        String runId = "it-run";
        Path outDir = outBase.resolve(runId);

        OptimizeSpec spec = new OptimizeSpec(
                new OptimizeSpec.Run(runId, outBase, 123L),
                new OptimizeSpec.Engine("null-engine"),
                new OptimizeSpec.Assets(List.of("map-8x8"), "standard-units", List.of("faction-a", "faction-b")),
                new OptimizeSpec.Bots(List.of(
                        // Минимальный портфель 2 бота
                        new com.mycompany.rtsstand.core.BotSpec("a", com.mycompany.rtsstand.core.BotType.BUILTIN, "RandomBiased", Map.of(), null),
                        new com.mycompany.rtsstand.core.BotSpec("b", com.mycompany.rtsstand.core.BotType.BUILTIN, "LightRush", Map.of(), null)
                )),
                new OptimizeSpec.SelfPlay(
                        1,
                        50,
                        new OptimizeSpec.SelfPlay.Scheduler("round-robin", true),
                        new OptimizeSpec.SelfPlay.Parallelism(OptimizeSpec.SelfPlay.Parallelism.Mode.IN_PROCESS, 1)
                ),
                new OptimizeSpec.Verifier(true, true, new OptimizeSpec.Verifier.Uppaal(null, null, 1000L)),
                new OptimizeSpec.Optimizer(
                        OptimizeSpec.Optimizer.Algorithm.NSGA2,
                        new OptimizeSpec.Optimizer.Budget(10, null, 5, 5),
                        new OptimizeSpec.Optimizer.Initialization(true, 5),
                        new OptimizeSpec.Optimizer.Objectives(
                                List.of("fairness", "apmProxy", "avgDuration"),
                                List.of("diversity")
                        ),
                        new OptimizeSpec.Optimizer.Constraints(true),
                        new OptimizeSpec.Optimizer.Caching(false, null)
                ),
                new OptimizeSpec.Dashboard(true)
        );

        // SelfPlay spy: запрещаем вызовы для x < 0.5 (так как fake-uppaal будет FAIL)
        AtomicInteger selfPlayCalls = new AtomicInteger(0);
        SelfPlayEvaluator selfPlay = (rid, baseSeed, patch, params, s) -> {
            double x = params.values().getOrDefault("x", 0.5);
            if (x < 0.5) {
                throw new IllegalStateException("SelfPlay вызван для кандидата, который должен быть отфильтрован verifier-ом (x < 0.5)");
            }
            selfPlayCalls.incrementAndGet();
            return new SelfPlayEvalResult(
                    new ObjectiveVector(List.of(Math.abs(x - 0.5), 0.0, 1.0, 10.0)),
                    null,
                    List.of()
            );
        };

        // Fake UPPAAL verifier: FAIL если x < 0.5, PASS иначе.
        Verifier fakeUppaal = new Verifier() {
            @Override
            public VerificationResult verify(FormalModelBundle model, EnginePatch patch) {
                double x = 0.0;
                if (patch != null && patch.scalarUpdates() != null) {
                    x = patch.scalarUpdates().getOrDefault("x", 0.0);
                }
                if (x < 0.5) {
                    return new VerificationResult(false, "uppaal",
                            List.of(new com.mycompany.rtsstand.balance.ir.Violation("toy.fail", "x<0.5")),
                            Map.of(),
                            null);
                }
                return new VerificationResult(true, "uppaal", List.of(), Map.of(), null);
            }
        };

        PipelineRunner runner = new PipelineRunner(
                new Nsga2Optimizer(),
                new NullExtractor(),
                new StaticVerifier(),
                fakeUppaal,
                selfPlay
        );

        RunArtifacts artifacts = runner.run(spec);

        assertTrue(Files.exists(artifacts.runDir().resolve("run.json")));
        assertTrue(Files.exists(artifacts.runDir().resolve("pareto.json")));
        assertTrue(Files.exists(artifacts.runDir().resolve("pareto.csv")));
        assertTrue(Files.exists(artifacts.runDir().resolve("verifier_report.json")));
        assertTrue(Files.exists(artifacts.runDir().resolve("dashboard.html")));

        assertTrue(selfPlayCalls.get() > 0, "SelfPlay должен быть вызван хотя бы раз для PASS кандидатов");
    }
}


