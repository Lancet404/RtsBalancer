package com.mycompany.rtsstand.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Ручной тест для генерации примера dashboard.html с реалистичными данными.
 * Запускается вручную: java -cp ... DashboardGeneratorManualTest
 */
public class DashboardGeneratorManualTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();

    public static void main(String[] args) throws Exception {
        Path exampleDir = Path.of("example-dashboard");
        Files.createDirectories(exampleDir);

        // Генерируем реалистичные данные
        List<ParetoEntry> pareto = generateParetoData(20);
        RunSummary summary = generateSummary();
        VerifierReport verifier = generateVerifierReport();
        String matchesCsv = generateMatchesCsv(100);

        // Пишем файлы
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(exampleDir.resolve("pareto.json").toFile(), pareto);
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(exampleDir.resolve("summary.json").toFile(), summary);
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(exampleDir.resolve("verifier_report.json").toFile(), verifier);
        Files.writeString(exampleDir.resolve("matches.csv"), matchesCsv);

        // Генерируем dashboard
        DashboardGenerator.generate(exampleDir);

        System.out.println("Dashboard создан: " + exampleDir.resolve("dashboard.html").toAbsolutePath());
        System.out.println("Откройте в браузере: open " + exampleDir.resolve("dashboard.html").toAbsolutePath());
    }

    private static List<ParetoEntry> generateParetoData(int count) {
        Random rnd = new Random(42);
        List<ParetoEntry> entries = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            double x = 0.2 + rnd.nextDouble() * 0.6;
            double y = 0.2 + rnd.nextDouble() * 0.6;

            double fairness = Math.abs(x - 0.5);
            double diversity = 1.0 - Math.abs(y - 0.5);
            double apmProxy = 5.0 + rnd.nextDouble() * 10.0;
            double avgDuration = 100.0 + rnd.nextDouble() * 100.0;

            entries.add(new ParetoEntry(
                    new ParameterVector(Map.of("x", x, "y", y, "speed", 1.0 + rnd.nextDouble())),
                    new ObjectiveVector(List.of(fairness, diversity, apmProxy, avgDuration)),
                    new VerificationResult(true, "static", List.of(), Map.of(), null),
                    Map.of("seed", String.valueOf(i), "timestamp", "2025-12-22T10:30:00Z")
            ));
        }

        return entries;
    }

    private static RunSummary generateSummary() {
        return new RunSummary(
                "example-run-2025-12-22",
                1000,
                Map.of("botA", 0.52, "botB", 0.48),
                Map.of("botA", 520, "botB", 480),
                155.3,
                152.0,
                210.0,
                Map.of("botA", 12.5, "botB", 11.2),
                Map.of("Worker", 45.0, "Base", 25.0, "Barracks", 15.0, "Heavy", 10.0, "Ranged", 5.0),
                Map.of("seed", 123, "populationSize", 40, "maxEvaluations", 200),
                null  // winrateMatrix (optional)
        );
    }

    private static VerifierReport generateVerifierReport() {
        return new VerifierReport(
                800,
                180,
                45,
                575,
                Map.of(
                        "hp.positive", 60,
                        "speed.limit", 50,
                        "cost.positive", 40,
                        "spawn.valid", 30
                ),
                Map.of(
                        "deadlock", 25,
                        "timeout", 20
                ),
                List.of(
                        "x=0.05,y=0.1,speed=0.5",
                        "x=0.95,y=0.95,speed=5.0",
                        "x=0.1,y=0.05,speed=0.1"
                )
        );
    }

    private static String generateMatchesCsv(int count) {
        Random rnd = new Random(42);
        StringBuilder csv = new StringBuilder("botA,botB,winner,duration,apmA,apmB\n");

        for (int i = 0; i < count; i++) {
            String botA = "botA";
            String botB = "botB";
            double duration = 100 + rnd.nextDouble() * 150;
            double apmA = 10 + rnd.nextDouble() * 5;
            double apmB = 9 + rnd.nextDouble() * 5;

            double p = rnd.nextDouble();
            String winner = p < 0.52 ? "botA" : (p < 1.0 ? "botB" : "DRAW");

            csv.append(String.format("%s,%s,%s,%.1f,%.2f,%.2f\n",
                    botA, botB, winner, duration, apmA, apmB));
        }

        return csv.toString();
    }
}

