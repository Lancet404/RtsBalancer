package com.mycompany.rtsstand.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mycompany.rtsstand.core.*;
import com.mycompany.rtsstand.core.util.FingerprintComputer;
import com.mycompany.rtsstand.engine.GameEngine;
import com.mycompany.rtsstand.engine.NullEngine;
import com.mycompany.rtsstand.metrics.RunAggregator;
import com.mycompany.rtsstand.runner.BatchRunner;
import com.mycompany.rtsstand.tournament.RoundRobinScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;

/**
 * Команда запуска эксперимента.
 */
@Command(
    name = "run",
    description = "Запустить эксперимент"
)
public class RunCommand implements Callable<Integer> {
    private static final Logger log = LoggerFactory.getLogger(RunCommand.class);
    
    @Option(
        names = {"--config", "-c"},
        description = "Путь к конфигурационному файлу YAML (по умолчанию: configs/experiment-microrts.yaml)"
    )
    private Path configFile;
    
    @Option(
        names = {"--out", "-o"},
        description = "Директория для сохранения результатов (по умолчанию: runs)"
    )
    private Path outDir;
    
    @Option(
        names = {"--git-commit"},
        description = "Git commit hash (опционально)"
    )
    private String gitCommit;

    @Override
    public Integer call() {
        try {
            // Загружаем application.properties
            AppConfig.load();
            
            // Используем дефолтные значения, если не заданы
            Path config = configFile != null ? configFile : AppConfig.getDefaultRunConfig();
            Path output = outDir != null ? outDir : AppConfig.getOutputDir();
            
            System.out.println("=== RTS Benchmark Stand ===");
            System.out.println("Конфигурация: " + config);
            
            // 1. Загружаем спецификацию
            ExperimentSpec spec = loadExperimentSpec(config);
            System.out.println("Загружена спецификация:");
            System.out.println("  - Engine: " + spec.getEngineId());
            System.out.println("  - Bots: " + spec.getBotIds());
            System.out.println("  - Maps: " + spec.getMaps());
            System.out.println("  - Repeats: " + spec.getRepeats());
            
            // 2. Вычисляем fingerprint
            FingerprintComputer computer = new FingerprintComputer();
            RunFingerprint fingerprint = computer.compute(
                spec,
                gitCommit,
                "null-engine-1.0"
            );
            System.out.println("Fingerprint: " + fingerprint.getHash().substring(0, 12) + "...");
            
            // 3. Создаем выходную директорию
            Path runDir = createRunDirectory(output, fingerprint);
            System.out.println("Результаты будут сохранены в: " + runDir);
            
            // 4. Генерируем матчи с помощью RoundRobinScheduler
            long baseSeed = System.currentTimeMillis();
            RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, baseSeed);
            List<MatchSpec> matchSpecs = scheduler.generateMatches();
            System.out.println("Сгенерировано " + matchSpecs.size() + " матчей");
            
            // 5. Запускаем эксперимент
            GameEngine engine = createEngine(spec.getEngineId());
            // Прокидываем BotSpec в microRTS движок (чтобы BotFactory работал по BotSpec.impl + лимитам)
            if (engine instanceof com.mycompany.rtsstand.engine.microrts.MicroRtsEngine microRtsEngine) {
                microRtsEngine.setBotSpecs(spec.getBots());
            }
            BatchRunner runner = new BatchRunner(engine, spec.getParallelism());
            
            System.out.println("\nЗапуск эксперимента...");
            long startTime = System.currentTimeMillis();
            
            BatchRunner.RunResult result = runner.runExperiment(spec, matchSpecs);
            
            long duration = System.currentTimeMillis() - startTime;
            System.out.println("Завершено за " + duration + "ms");
            System.out.println("Матчей сыграно: " + result.getMatches().size());
            
            // 6. Сохраняем результаты
            saveResults(runDir, spec, fingerprint, result, matchSpecs);
            
            System.out.println("\n✓ Эксперимент завершен успешно");
            System.out.println("Результаты: " + runDir);
            
            return 0;
        } catch (Exception e) {
            System.err.println("Ошибка: " + e.getMessage());
            log.error("Ошибка выполнения команды run", e);
            return 1;
        }
    }

    /**
     * Загружает спецификацию эксперимента из YAML.
     */
    private ExperimentSpec loadExperimentSpec(Path configFile) throws IOException {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        mapper.registerModule(new JavaTimeModule());
        
        return mapper.readValue(configFile.toFile(), ExperimentSpec.class);
    }

    /**
     * Создает движок по ID.
     */
    private GameEngine createEngine(String engineId) {
        switch (engineId) {
            case "null-engine":
                return new NullEngine();
                
            case "microrts":
                return createMicroRtsEngine();
                
            default:
                throw new IllegalArgumentException("Неизвестный движок: " + engineId);
        }
    }
    
    /**
     * Создает MicroRtsEngine с помощью рефлексии.
     */
    private GameEngine createMicroRtsEngine() {
        try {
            Class<?> engineClass = Class.forName(
                    "com.mycompany.rtsstand.engine.microrts.MicroRtsEngine");
            return (GameEngine) engineClass.getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            System.err.println("ОШИБКА: MicroRtsEngine не найден.");
            System.err.println("Убедитесь что engine-microrts подключен и microRTS установлен.");
            System.err.println("См. MICRORTS_SETUP.md для инструкций.");
            throw new RuntimeException("MicroRTS движок недоступен", e);
        } catch (Exception e) {
            throw new RuntimeException("Не удалось создать MicroRTS движок", e);
        }
    }

    /**
     * Создает директорию для результатов.
     */
    private Path createRunDirectory(Path baseDir, RunFingerprint fingerprint) throws IOException {
        if (baseDir == null) {
            baseDir = Paths.get("runs");
        }
        
        // Формат: runs/2025-12-21T15-30-45_abc123de
        String timestamp = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss"));
        String hash = fingerprint.getHash().substring(0, 8);
        String dirName = timestamp + "_" + hash;
        
        Path runDir = baseDir.resolve(dirName);
        Files.createDirectories(runDir);
        
        return runDir;
    }

    /**
     * Сохраняет результаты эксперимента.
     */
    private void saveResults(
            Path runDir,
            ExperimentSpec spec,
            RunFingerprint fingerprint,
            BatchRunner.RunResult result,
            List<MatchSpec> matchSpecs) throws IOException {
        
        // 1. Сохраняем run.json (fingerprint + config)
        saveRunMetadata(runDir, spec, fingerprint);
        
        // 2. Сохраняем matches.csv
        saveMatchesCsv(runDir, result.getMatches());
        
        // 3. Сохраняем summary.json
        saveSummary(runDir, spec, result, matchSpecs);
    }

    /**
     * Сохраняет метаданные запуска.
     */
    private void saveRunMetadata(
            Path runDir,
            ExperimentSpec spec,
            RunFingerprint fingerprint) throws IOException {
        
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("fingerprint", fingerprint);
        metadata.put("config", spec);
        
        Path file = runDir.resolve("run.json");
        mapper.writeValue(file.toFile(), metadata);
        
        System.out.println("Сохранено: run.json");
    }

    /**
     * Сохраняет результаты матчей в CSV.
     */
    private void saveMatchesCsv(Path runDir, List<MatchResult> matches) throws IOException {
        Path file = runDir.resolve("matches.csv");
        
        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            // Заголовок
            writer.write("matchId,winner,ticks,endReason,resourcesA,resourcesB,");
            writer.write("unitsA,unitsB,killsA,killsB,actionsA,actionsB,errors\n");
            
            // Строки
            for (MatchResult match : matches) {
                MatchResult.MatchStats stats = match.getStats();
                
                writer.write(csvEscape(match.getMatchId()));
                writer.write(",");
                writer.write(match.getWinner().name());
                writer.write(",");
                writer.write(String.valueOf(match.getTicks()));
                writer.write(",");
                writer.write(match.getEndReason().name());
                writer.write(",");
                writer.write(String.valueOf(stats.getResourcesA()));
                writer.write(",");
                writer.write(String.valueOf(stats.getResourcesB()));
                writer.write(",");
                writer.write(String.valueOf(stats.getUnitCountA()));
                writer.write(",");
                writer.write(String.valueOf(stats.getUnitCountB()));
                writer.write(",");
                writer.write(String.valueOf(stats.getKillsA()));
                writer.write(",");
                writer.write(String.valueOf(stats.getKillsB()));
                writer.write(",");
                writer.write(String.valueOf(stats.getActionsA()));
                writer.write(",");
                writer.write(String.valueOf(stats.getActionsB()));
                writer.write(",");
                writer.write(csvEscape(match.getErrors().isEmpty() ? 
                    "" : String.join("; ", match.getErrors())));
                writer.write("\n");
            }
        }
        
        System.out.println("Сохранено: matches.csv (" + matches.size() + " строк)");
    }

    /**
     * Сохраняет сводку результатов.
     */
    private void saveSummary(
            Path runDir,
            ExperimentSpec spec,
            BatchRunner.RunResult result,
            List<MatchSpec> matchSpecs) throws IOException {
        
        // Используем RunAggregator для вычисления метрик
        RunAggregator aggregator = new RunAggregator();
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(
                result.getMatches(), matchSpecs);
        
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalMatches", result.getMatches().size());
        summary.put("bots", spec.getBotIds());
        
        // Winrate matrix
        summary.put("winrates", convertWinrateMatrix(metrics.getWinrates()));
        
        // Fairness
        summary.put("fairness", String.format("%.3f", metrics.getFairness()));
        
        // Duration stats
        Map<String, Object> durationStats = new LinkedHashMap<>();
        durationStats.put("avgTicks", String.format("%.2f", metrics.getDurationStats().getAvg()));
        durationStats.put("medianTicks", metrics.getDurationStats().getMedian());
        durationStats.put("p95Ticks", metrics.getDurationStats().getP95());
        summary.put("durationStats", durationStats);
        
        // APM stats
        Map<String, Object> apmStats = new LinkedHashMap<>();
        apmStats.put("avgApmA", String.format("%.2f", metrics.getApmStats().getAvgApmA()));
        apmStats.put("avgApmB", String.format("%.2f", metrics.getApmStats().getAvgApmB()));
        apmStats.put("maxApmA", String.format("%.2f", metrics.getApmStats().getMaxApmA()));
        apmStats.put("maxApmB", String.format("%.2f", metrics.getApmStats().getMaxApmB()));
        summary.put("apmStats", apmStats);
        
        // Diversity (заглушка)
        Map<String, Object> diversity = new LinkedHashMap<>();
        diversity.put("score", metrics.getDiversity().getScore());
        diversity.put("status", metrics.getDiversity().getStatus());
        summary.put("diversity", diversity);
        
        // End reasons (для совместимости)
        Map<String, Long> endReasonCounts = result.getMatches().stream()
            .collect(java.util.stream.Collectors.groupingBy(
                m -> m.getEndReason().name(),
                java.util.stream.Collectors.counting()
            ));
        summary.put("endReasons", endReasonCounts);
        
        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        
        Path file = runDir.resolve("summary.json");
        mapper.writeValue(file.toFile(), summary);
        
        System.out.println("Сохранено: summary.json");
    }
    
    /**
     * Конвертирует WinrateMatrix в JSON-совместимый формат.
     */
    private Map<String, Map<String, Object>> convertWinrateMatrix(
            RunAggregator.WinrateMatrix winrates) {
        
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        
        for (Map.Entry<String, Map<String, RunAggregator.WinrateData>> entry : 
                winrates.getMatrix().entrySet()) {
            
            String bot = entry.getKey();
            Map<String, Object> opponentStats = new LinkedHashMap<>();
            
            for (Map.Entry<String, RunAggregator.WinrateData> opponentEntry : 
                    entry.getValue().entrySet()) {
                
                String opponent = opponentEntry.getKey();
                RunAggregator.WinrateData data = opponentEntry.getValue();
                
                Map<String, Object> stats = new LinkedHashMap<>();
                stats.put("wins", data.getWins());
                stats.put("losses", data.getLosses());
                stats.put("draws", data.getDraws());
                stats.put("winrate", String.format("%.2f", data.getWinrate()));
                
                opponentStats.put(opponent, stats);
            }
            
            result.put(bot, opponentStats);
        }
        
        return result;
    }

    /**
     * Экранирует значение для CSV.
     */
    private String csvEscape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

