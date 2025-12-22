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
            description = "Путь к optimize.yaml",
            required = true
    )
    private Path configFile;

    @Option(
            names = {"--out", "-o"},
            description = "Выходная директория. Можно указать как runs (база) или runs/<runId> (полный путь)."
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
            OptimizeSpec spec = OptimizeSpecLoader.load(configFile);
            spec = applyOutOverride(spec, outDir);

            if (dryRun) {
                printPlan(spec);
                return 0;
            }

            PipelineRunner runner = PipelineRunner.fromSpec(spec);
            RunArtifacts artifacts = runner.run(spec);

            System.out.println("✓ optimize завершён");
            System.out.println("runDir: " + artifacts.runDir().toAbsolutePath());
            System.out.println("pareto: " + artifacts.runDir().resolve("pareto.json").toAbsolutePath());
            System.out.println("dashboard: " + artifacts.runDir().resolve("dashboard.html").toAbsolutePath());
            return 0;
        } catch (Exception e) {
            System.err.println("Ошибка optimize: " + e.getMessage());
            log.error("Ошибка выполнения команды optimize", e);
            return 1;
        }
    }

    private static OptimizeSpec applyOutOverride(OptimizeSpec spec, Path outOverride) {
        if (outOverride == null) return spec;

        // Если пользователь передал runs/<runId> и runId не задан — извлекаем его из имени папки
        String runId = spec.run.runId;
        if ((runId == null || runId.isBlank()) && outOverride.getFileName() != null) {
            runId = outOverride.getFileName().toString();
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


