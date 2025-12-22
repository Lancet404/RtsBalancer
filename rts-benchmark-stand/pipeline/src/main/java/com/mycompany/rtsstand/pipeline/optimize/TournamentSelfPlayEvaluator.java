package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.MatchSpec;
import com.mycompany.rtsstand.core.SeedPolicy;
import com.mycompany.rtsstand.engine.GameEngine;
import com.mycompany.rtsstand.engine.NullEngine;
import com.mycompany.rtsstand.metrics.RunAggregator;
import com.mycompany.rtsstand.runner.BatchRunner;
import com.mycompany.rtsstand.tournament.RoundRobinScheduler;
import com.mycompany.rtsstand.dashboard.MatchRecord;
import com.mycompany.rtsstand.dashboard.RunSummary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Self-play оценка поверх существующего стенда (RoundRobinScheduler + BatchRunner + RunAggregator).
 *
 * В текущей реализации EnginePatch не применяется к движку (движки пока не поддерживают patch),
 * но сохраняется/учитывается на уровне параметров и кэша.
 */
public final class TournamentSelfPlayEvaluator implements SelfPlayEvaluator {

    @Override
    public SelfPlayEvalResult evaluate(
            String runId,
            long baseSeed,
            EnginePatch patch,
            ParameterVector parameters,
            OptimizeSpec spec
    ) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(spec.engine, "spec.engine");
        Objects.requireNonNull(spec.assets, "spec.assets");
        Objects.requireNonNull(spec.bots, "spec.bots");
        Objects.requireNonNull(spec.selfplay, "spec.selfplay");

        if (spec.selfplay.parallelism.mode == OptimizeSpec.SelfPlay.Parallelism.Mode.PROCESS) {
            throw new IllegalArgumentException("selfplay.parallelism.mode=PROCESS пока не реализован (используйте IN_PROCESS)");
        }

        GameEngine engine = createEngine(spec.engine.engineId);

        // Применяем патч к движку (изменение баланса)
        if (patch != null && engine instanceof com.mycompany.rtsstand.engine.microrts.MicroRtsEngine microRtsEngine) {
            microRtsEngine.applyPatch(patch);
        }

        // Прокидываем BotSpec в microRTS движок (чтобы BotFactory работал по BotSpec.impl + лимитам)
        if (engine instanceof com.mycompany.rtsstand.engine.microrts.MicroRtsEngine microRtsEngine) {
            microRtsEngine.setBotSpecs(spec.bots.portfolio);
        }

        ExperimentSpec exp = new ExperimentSpec(
                spec.engine.engineId,
                spec.assets.maps,
                spec.assets.unitSetId,
                spec.assets.factions,
                spec.bots.portfolio,
                spec.selfplay.repeatsPerPair,
                spec.selfplay.maxTicks,
                SeedPolicy.DETERMINISTIC,
                spec.selfplay.parallelism.workers,
                ExperimentSpec.LoggingConfig.defaultConfig()
        );

        long candidateSeed = SeedMix.mix64(baseSeed ^ SeedMix.first8BytesFromSha256(parameters));
        RoundRobinScheduler scheduler = new RoundRobinScheduler(exp, candidateSeed);
        List<MatchSpec> matchSpecs = scheduler.generateMatches();

        BatchRunner runner = new BatchRunner(engine, exp.getParallelism());
        BatchRunner.RunResult runResult = runner.runExperiment(exp, matchSpecs);

        List<MatchResult> matches = runResult.getMatches();
        RunAggregator aggregator = new RunAggregator();
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(matches, matchSpecs);

        double fairness = metrics.getFairness();
        double diversity = metrics.getDiversity() != null ? metrics.getDiversity().getScore() : 0.0;
        
        // APM: реальный игрок обычно 50-200 APM, целевой диапазон 75-150 APM
        double avgApm = (metrics.getApmStats().getAvgApmA() + metrics.getApmStats().getAvgApmB()) / 2.0;
        double targetApmMin = 75.0;
        double targetApmMax = 150.0;
        double apmDeviation;
        if (avgApm < targetApmMin) {
            apmDeviation = targetApmMin - avgApm;
        } else if (avgApm > targetApmMax) {
            apmDeviation = avgApm - targetApmMax;
        } else {
            apmDeviation = 0.0;  // В целевом диапазоне
        }
        
        // Длительность: цель 5 минут = 300 секунд
        // avgDuration в тиках, нужно конвертировать: предполагаем ~1 tick ≈ 100ms в microRTS
        double avgDurationSeconds = metrics.getDurationStats().getAvg() * 0.1;  // тики → секунды
        double targetDurationSeconds = 300.0;  // 5 минут
        double durationDeviation = Math.abs(avgDurationSeconds - targetDurationSeconds);

        // ObjectiveVector: [fairness(min), diversity(max→min), apmDeviation(min), durationDeviation(min)]
        // diversity максимизируется, но в MOEA передаем как минимизацию: -diversity
        ObjectiveVector objectives = new ObjectiveVector(List.of(fairness, -diversity, apmDeviation, durationDeviation));

        Map<String, Double> botWinrates = computeAvgWinrates(metrics.getWinrates());
        Map<String, Integer> botWins = computeTotalWins(matches, matchSpecs);
        Map<String, Double> avgApmByBot = Map.of(
                "A", metrics.getApmStats().getAvgApmA(),
                "B", metrics.getApmStats().getAvgApmB()
        );
        
        // Конвертируем winrate matrix для dashboard
        RunSummary.WinrateMatrixData winrateMatrix = convertWinrateMatrix(metrics.getWinrates());

        RunSummary summary = new RunSummary(
                runId,
                matches.size(),
                botWinrates,
                botWins,
                metrics.getDurationStats().getAvg(),
                metrics.getDurationStats().getMedian(),
                metrics.getDurationStats().getP95(),
                avgApmByBot,
                Map.of("diversityScore", diversity, "diversityStatus", metrics.getDiversity().getStatus()),
                Map.of(
                        "engineId", spec.engine.engineId,
                        "maxTicks", spec.selfplay.maxTicks,
                        "repeatsPerPair", spec.selfplay.repeatsPerPair,
                        "candidateSeed", candidateSeed,
                        "patchEngineId", patch != null ? patch.engineId() : null
                ),
                winrateMatrix
        );

        List<MatchRecord> dashboardMatches = toDashboardMatches(matches, matchSpecs);

        return new SelfPlayEvalResult(objectives, summary, dashboardMatches);
    }

    private static GameEngine createEngine(String engineId) {
        return switch (engineId) {
            case "null-engine" -> new NullEngine();
            case "microrts" -> createMicroRtsEngine();
            default -> throw new IllegalArgumentException("Неизвестный движок: " + engineId);
        };
    }

    private static GameEngine createMicroRtsEngine() {
        try {
            Class<?> engineClass = Class.forName("com.mycompany.rtsstand.engine.microrts.MicroRtsEngine");
            return (GameEngine) engineClass.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new RuntimeException("Не удалось создать MicroRtsEngine", e);
        }
    }

    private static Map<String, Double> computeAvgWinrates(RunAggregator.WinrateMatrix matrix) {
        if (matrix == null || matrix.getMatrix() == null) return Map.of();

        Map<String, Double> out = new LinkedHashMap<>();
        for (var row : matrix.getMatrix().entrySet()) {
            String botA = row.getKey();
            var cols = row.getValue();
            if (cols == null || cols.isEmpty()) continue;
            double avg = cols.values().stream().mapToDouble(RunAggregator.WinrateData::getWinrate).average().orElse(0.0);
            out.put(botA, avg);
        }
        return Map.copyOf(out);
    }
    
    /**
     * Конвертирует RunAggregator.WinrateMatrix в RunSummary.WinrateMatrixData для dashboard.
     */
    private static RunSummary.WinrateMatrixData convertWinrateMatrix(RunAggregator.WinrateMatrix matrix) {
        if (matrix == null || matrix.getMatrix() == null) {
            return new RunSummary.WinrateMatrixData(Map.of());
        }
        
        Map<String, Map<String, RunSummary.WinrateEntry>> dashboardMatrix = new LinkedHashMap<>();
        
        for (var row : matrix.getMatrix().entrySet()) {
            String botA = row.getKey();
            Map<String, RunSummary.WinrateEntry> dashboardRow = new LinkedHashMap<>();
            
            for (var col : row.getValue().entrySet()) {
                String botB = col.getKey();
                RunAggregator.WinrateData data = col.getValue();
                
                dashboardRow.put(botB, new RunSummary.WinrateEntry(
                        data.getWinrate(),
                        data.getWins(),
                        data.getLosses(),
                        data.getDraws(),
                        data.getTotal()
                ));
            }
            
            dashboardMatrix.put(botA, Map.copyOf(dashboardRow));
        }
        
        return new RunSummary.WinrateMatrixData(Map.copyOf(dashboardMatrix));
    }

    private static Map<String, Integer> computeTotalWins(List<MatchResult> results, List<MatchSpec> matchSpecs) {
        if (results == null || matchSpecs == null) return Map.of();
        Map<String, MatchSpec> specById = new LinkedHashMap<>();
        for (MatchSpec ms : matchSpecs) specById.put(ms.getMatchId(), ms);

        Map<String, Integer> wins = new LinkedHashMap<>();
        for (MatchResult r : results) {
            MatchSpec ms = specById.get(r.getMatchId());
            if (ms == null) continue;
            String winnerBot = switch (r.getWinner()) {
                case A -> ms.getBotA();
                case B -> ms.getBotB();
                case DRAW -> "DRAW";
            };
            wins.put(winnerBot, wins.getOrDefault(winnerBot, 0) + 1);
        }
        return Map.copyOf(wins);
    }

    private static List<MatchRecord> toDashboardMatches(List<MatchResult> results, List<MatchSpec> matchSpecs) {
        Map<String, MatchSpec> specById = new LinkedHashMap<>();
        for (MatchSpec ms : matchSpecs) specById.put(ms.getMatchId(), ms);

        List<MatchRecord> out = new ArrayList<>();
        for (MatchResult r : results) {
            MatchSpec ms = specById.get(r.getMatchId());
            if (ms == null) continue;
            double apmA = r.getTicks() == 0 ? 0.0 : (double) r.getStats().getActionsA() / r.getTicks() * 1000.0;
            double apmB = r.getTicks() == 0 ? 0.0 : (double) r.getStats().getActionsB() / r.getTicks() * 1000.0;
            out.add(new MatchRecord(
                    ms.getBotA(),
                    ms.getBotB(),
                    r.getWinner().name(),
                    r.getTicks(),
                    apmA,
                    apmB
            ));
        }
        return List.copyOf(out);
    }
}


