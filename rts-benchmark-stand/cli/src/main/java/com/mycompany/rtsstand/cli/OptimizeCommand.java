package com.mycompany.rtsstand.cli;

import com.mycompany.rtsstand.pipeline.optimize.OptimizeSpec;
import com.mycompany.rtsstand.pipeline.optimize.OptimizeSpecLoader;
import com.mycompany.rtsstand.pipeline.optimize.PipelineRunner;
import com.mycompany.rtsstand.pipeline.optimize.RunArtifacts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Команда запуска полного optimize pipeline.
 */
@Command(
        name = "optimize",
        description = "Запустить optimize pipeline: Extractor -> Verifier -> SelfPlay -> NSGA-II -> Dashboard"
)
public class OptimizeCommand implements Callable<Integer> {

    private static final Logger log = LoggerFactory.getLogger(OptimizeCommand.class);

    @Option(
            names = {"--config", "-c"},
            description = "Путь к optimize.yaml (по умолчанию: configs/optimize-realistic.yaml)"
    )
    private Path configFile;

    @Option(
            names = {"--out", "-o"},
            description = "Выходная директория (по умолчанию: ${DEFAULT-VALUE})"
    )
    private Path outDir;

    @Option(
            names = {"--dry-run"},
            description = "Только загрузить и провалидировать конфиг, показать план и выйти"
    )
    private boolean dryRun;

    @Override
    public Integer call() {
        try {
            // Загружаем application.properties
            AppConfig.load();
            
            // Используем дефолтные значения, если не заданы
            Path config = configFile != null ? configFile : AppConfig.getDefaultOptimizeConfig();
            Path output = outDir != null ? outDir : AppConfig.getOutputDir();
            
            OptimizeSpec spec = OptimizeSpecLoader.load(config);
            spec = applyOutOverride(spec, output);

            if (dryRun) {
                printPlan(spec);
                return 0;
            }

            PipelineRunner runner = PipelineRunner.fromSpec(spec);
            RunArtifacts artifacts = runner.run(spec);

            System.out.println("\n✓ Оптимизация завершена");
            System.out.println("📁 Результаты:");
            System.out.println("   runDir: " + artifacts.runDir().toAbsolutePath());
            System.out.println("   pareto: " + artifacts.runDir().resolve("pareto.json").toAbsolutePath());
            System.out.println("   dashboard: " + artifacts.runDir().resolve("dashboard.html").toAbsolutePath());
            System.out.println("   логи: " + artifacts.runDir().resolve("logs").toAbsolutePath());
            
            // Автоматическое открытие dashboard, если настроено
            if (AppConfig.isDashboardAutoOpen()) {
                Path dashboardPath = artifacts.runDir().resolve("dashboard.html");
                if (dashboardPath.toFile().exists()) {
                    System.out.println("\n🌐 Открываем dashboard в браузере...");
                    try {
                        java.awt.Desktop.getDesktop().browse(dashboardPath.toUri());
                    } catch (Exception e) {
                        log.debug("Не удалось открыть dashboard автоматически: {}", e.getMessage());
                    }
                }
            }
            
            return 0;
        } catch (Exception e) {
            System.err.println("Ошибка optimize: " + e.getMessage());
            log.error("Ошибка выполнения команды optimize", e);
            return 1;
        }
    }

    private static OptimizeSpec applyOutOverride(OptimizeSpec spec, Path outOverride) {
        if (outOverride == null) return spec;

        // Если пользователь явно передал runs/<runId> и runId не задан — извлекаем его из имени папки
        // НО: не делаем этого, если outOverride - это просто базовая директория типа "runs"
        String runId = spec.run.runId;
        if ((runId == null || runId.isBlank()) && outOverride.getFileName() != null) {
            String fileName = outOverride.getFileName().toString();
            // Не используем имя директории как runId, если это типичная базовая директория
            if (!fileName.equals("runs") && !fileName.equals("output") && !fileName.equals("results")) {
                runId = fileName;
            }
        }

        OptimizeSpec.Run newRun = new OptimizeSpec.Run(
                runId,
                outOverride,
                spec.run.baseSeed
        );

        return new OptimizeSpec(
                newRun,
                spec.engine,
                spec.assets,
                spec.bots,
                spec.selfplay,
                spec.verifier,
                spec.optimizer,
                spec.dashboard
        );
    }

    private static void printPlan(OptimizeSpec spec) {
        String runId = (spec.run.runId != null && !spec.run.runId.isBlank()) ? spec.run.runId : "<timestamp>";
        System.out.println("=== DRY RUN ===");
        System.out.println("runId: " + runId);
        System.out.println("outDir: " + spec.run.outDir.toAbsolutePath());
        System.out.println("engineId: " + spec.engine.engineId);
        System.out.println("bots: " + spec.bots.portfolio.size());
        System.out.println("maps: " + spec.assets.maps.size());
        System.out.println("factions: " + spec.assets.factions.size());
        System.out.println("selfplay repeatsPerPair: " + spec.selfplay.repeatsPerPair);
        System.out.println("selfplay maxTicks: " + spec.selfplay.maxTicks);
        System.out.println("selfplay workers: " + spec.selfplay.parallelism.workers);
        System.out.println("verifier static: " + spec.verifier.enableStatic);
        System.out.println("verifier uppaal: " + spec.verifier.enableUppaal);
        System.out.println("optimizer: " + spec.optimizer.algorithm);
        System.out.println("optimizer populationSize: " + spec.optimizer.budget.populationSize);
        System.out.println("optimizer evaluations: " + spec.optimizer.budget.evaluations);
        System.out.println("dashboard: " + spec.dashboard.enabled);
    }
}


