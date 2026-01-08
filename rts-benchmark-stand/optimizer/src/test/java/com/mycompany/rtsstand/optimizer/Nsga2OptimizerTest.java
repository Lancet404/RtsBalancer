package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.balance.ir.Violation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Nsga2OptimizerTest {

    @TempDir
    Path tempDir;

    @Test
    @Timeout(10)
    void nsga2_findsMultipleNondominated_andIsReproducible_withFixedSeed() throws Exception {
        var schema = new ParameterSchema(
                List.of(
                        new ParameterDef("x", 0.0, 1.0, 0.1, 0.5),
                        new ParameterDef("y", 0.0, 1.0, 0.1, 0.5)
                ),
                Map.of("engine", "test")
        );

        var cfg = new Nsga2Config(
                123L,
                40,
                200,
                true,
                true
        );

        var selfPlayCalls = new AtomicInteger(0);

        // Static: x >= 0.2
        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyStatic = (p, s) -> {
            double x = p.values().get("x");
            if (x < 0.2) {
                return new VerificationResult(false, "static",
                        List.of(new Violation("static.feasible", "x=%s < 0.2".formatted(x))),
                        Map.of(),
                        null);
            }
            return new VerificationResult(true, "static", List.of(), Map.of(), null);
        };

        // Uppaal: y <= 0.9
        BiFunction<ParameterVector, ParameterSchema, VerificationResult> verifyUppaal = (p, s) -> {
            double y = p.values().get("y");
            if (y > 0.9) {
                return new VerificationResult(false, "uppaal",
                        List.of(new Violation("uppaal.safe", "y=%s > 0.9".formatted(y))),
                        Map.of(),
                        null);
            }
            return new VerificationResult(true, "uppaal", List.of(), Map.of(), null);
        };

        // Self-play: deterministic objectives; гарантируем, что его не вызывают для infeasible.
        Function<ParameterVector, ObjectiveVector> selfPlay = (p) -> {
            double x = p.values().get("x");
            double y = p.values().get("y");
            if (x < 0.2 || y > 0.9) {
                throw new IllegalStateException("SelfPlay вызван для infeasible кандидата: x=" + x + ", y=" + y);
            }
            selfPlayCalls.incrementAndGet();

            double fairness = Math.abs(x - 0.5);            // min
            double diversity = 1.0 - Math.abs(y - 0.5);     // max
            double apmProxy = x + y;                        // min
            double avgDuration = 1.0 + x;                   // min
            return new ObjectiveVector(List.of(fairness, diversity, apmProxy, avgDuration));
        };

        var optimizer = new Nsga2Optimizer();

        Path out1 = tempDir.resolve("run1");
        var pareto1 = optimizer.optimize(schema, cfg, verifyStatic, verifyUppaal, selfPlay, new EvaluationCache(), out1, null);

        Path out2 = tempDir.resolve("run2");
        var pareto2 = optimizer.optimize(schema, cfg, verifyStatic, verifyUppaal, selfPlay, new EvaluationCache(), out2, null);

        assertTrue(selfPlayCalls.get() > 0, "SelfPlay должен быть вызван хотя бы один раз");

        assertTrue(pareto1.size() >= 2, "Ожидаем несколько недоминируемых решений, получено: " + pareto1.size());
        assertEquals(
                pareto1.stream().map(e -> ParameterVectorHasher.sha256(e.parameters())).sorted().toList(),
                pareto2.stream().map(e -> ParameterVectorHasher.sha256(e.parameters())).sorted().toList()
        );

        assertTrue(Files.exists(out1.resolve("pareto.json")));
        assertTrue(Files.exists(out1.resolve("pareto.csv")));
        assertTrue(Files.size(out1.resolve("pareto.csv")) > 0);
    }
}


