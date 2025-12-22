package com.mycompany.rtsstand.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardGeneratorTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @TempDir
    Path tempDir;

    @Test
    void generate_createsDashboardHtml_withCharts() throws Exception {
        // Подготовка fake-данных
        var pareto = List.of(
                new ParetoEntry(
                        new ParameterVector(Map.of("x", 0.5, "y", 0.7)),
                        new ObjectiveVector(List.of(0.1, 0.8, 5.0, 100.0)),
                        new VerificationResult(true, "verified", List.of(), Map.of(), null),
                        Map.of("seed", "123")
                ),
                new ParetoEntry(
                        new ParameterVector(Map.of("x", 0.6, "y", 0.6)),
                        new ObjectiveVector(List.of(0.15, 0.75, 4.5, 105.0)),
                        new VerificationResult(true, "verified", List.of(), Map.of(), null),
                        Map.of("seed", "123")
                )
        );

        var summary = new RunSummary(
                "test-run",
                100,
                Map.of("botA", 0.55, "botB", 0.45),
                Map.of("botA", 55, "botB", 45),
                150.5,
                148.0,
                200.0,
                Map.of("botA", 12.3, "botB", 10.8),
                Map.of("worker", 50.0, "base", 30.0, "barracks", 20.0),
                Map.of("seed", "123", "populationSize", 40),
                null  // winrateMatrix (optional)
        );

        var verifier = new VerifierReport(
                500,
                120,
                30,
                350,
                Map.of("hp.positive", 50, "speed.limit", 70),
                Map.of("deadlock", 30),
                List.of("x=0.1,y=0.05", "x=0.05,y=0.95")
        );

        // Пишем файлы
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(tempDir.resolve("pareto.json").toFile(), pareto);
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(tempDir.resolve("summary.json").toFile(), summary);
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(tempDir.resolve("verifier_report.json").toFile(), verifier);

        String matchesCsv = """
                botA,botB,winner,duration,apmA,apmB
                botA,botB,botA,150,12.5,10.2
                botA,botB,botB,145,11.8,11.0
                botA,botB,DRAW,160,13.0,10.5
                """;
        Files.writeString(tempDir.resolve("matches.csv"), matchesCsv);

        // Генерация dashboard
        DashboardGenerator.generate(tempDir);

        // Проверка
        Path dashboard = tempDir.resolve("dashboard.html");
        assertTrue(Files.exists(dashboard), "dashboard.html должен быть создан");

        String html = Files.readString(dashboard);
        assertTrue(html.contains("Pareto Front"), "HTML должен содержать график Pareto");
        assertTrue(html.contains("Winrate Matrix"), "HTML должен содержать winrate");
        assertTrue(html.contains("Duration Distribution"), "HTML должен содержать duration");
        assertTrue(html.contains("APM Comparison"), "HTML должен содержать APM");
        assertTrue(html.contains("Diversity by Usage"), "HTML должен содержать diversity");
        assertTrue(html.contains("chart.js"), "HTML должен содержать Chart.js CDN");
        assertTrue(Files.size(dashboard) > 1000, "HTML не должен быть пустым");
    }
}

