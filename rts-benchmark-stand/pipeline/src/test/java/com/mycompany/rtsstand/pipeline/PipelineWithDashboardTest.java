package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.extractor.microrts.MicroRtsExtractor;
import com.mycompany.rtsstand.optimizer.Nsga2Config;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineWithDashboardTest {

    @TempDir
    Path tempDir;

    @Test
    @Timeout(15)
    void pipeline_createsDashboardHtml_afterOptimization() throws Exception {
        var extractor = new MicroRtsExtractor();
        var staticVerifier = new StaticVerifier();

        // Mock SelfPlay: детерминированная функция
        SelfPlayRunner selfPlay = (p) -> {
            double x = p.values().getOrDefault("x", 0.5);
            double y = p.values().getOrDefault("y", 0.5);
            return new ObjectiveVector(List.of(
                    Math.abs(x - 0.5),          // fairness
                    1.0 - Math.abs(y - 0.5),    // diversity
                    x + y,                      // apmProxy
                    1.0 + x                     // avgDuration
            ));
        };

        var pipeline = new OptimizationPipeline(extractor, staticVerifier, null, selfPlay);

        var config = new Nsga2Config(
                42L,
                20,
                100,
                true,
                false
        );

        Path runDir = pipeline.run(config, tempDir);

        // Проверяем, что dashboard.html создан
        Path dashboard = runDir.resolve("dashboard.html");
        assertTrue(Files.exists(dashboard), "dashboard.html должен быть создан");

        String html = Files.readString(dashboard);
        assertTrue(html.contains("Pareto Front"), "HTML должен содержать график Pareto");
        assertTrue(html.contains("chart.js"), "HTML должен содержать Chart.js CDN");
        assertTrue(Files.size(dashboard) > 1000, "HTML не должен быть пустым");

        // Проверяем, что pareto.json тоже есть
        assertTrue(Files.exists(runDir.resolve("pareto.json")), "pareto.json должен существовать");
        assertTrue(Files.exists(runDir.resolve("pareto.csv")), "pareto.csv должен существовать");
    }
}

