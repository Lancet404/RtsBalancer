package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.*;
import com.mycompany.rtsstand.core.util.DeterministicSeedGenerator;
import com.mycompany.rtsstand.engine.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;

/**
 * Batch runner для параллельного выполнения матчей.
 */
public class BatchRunner {
    private static final Logger log = LoggerFactory.getLogger(BatchRunner.class);
    private final GameEngine engine;
    private final int parallelism;

    public BatchRunner(GameEngine engine, int parallelism) {
        this.engine = Objects.requireNonNull(engine, "engine не может быть null");
        this.parallelism = Math.max(1, parallelism);
    }

    /**
     * Запускает эксперимент согласно спецификации.
     * 
     * @param spec спецификация эксперимента
     * @return результаты всех матчей
     */
    public RunResult runExperiment(ExperimentSpec spec) {
        log.info("Запуск эксперимента: {} ботов, {} карт, {} повторов", 
                 spec.getBots().size(), spec.getMaps().size(), spec.getRepeats());

        List<MatchSpec> matchSpecs = generateMatchSpecs(spec);
        log.info("Сгенерировано {} матчей", matchSpecs.size());

        List<MatchResult> results = runMatches(matchSpecs);
        
        log.info("Завершено {} матчей", results.size());
        return new RunResult(spec, results);
    }

    /**
     * Запускает эксперимент с заранее сгенерированными спецификациями матчей.
     * 
     * Рекомендуется использовать RoundRobinScheduler для генерации matchSpecs.
     * 
     * @param spec спецификация эксперимента
     * @param matchSpecs список спецификаций матчей
     * @return результаты всех матчей
     */
    public RunResult runExperiment(ExperimentSpec spec, List<MatchSpec> matchSpecs) {
        log.info("Запуск эксперимента: {} матчей", matchSpecs.size());

        List<MatchResult> results = runMatches(matchSpecs);
        
        log.info("Завершено {} матчей", results.size());
        return new RunResult(spec, results);
    }

    /**
     * Генерирует спецификации всех матчей.
     */
    private List<MatchSpec> generateMatchSpecs(ExperimentSpec spec) {
        List<MatchSpec> matchSpecs = new ArrayList<>();
        
        // Генератор детерминированных seed'ов
        DeterministicSeedGenerator seedGen = new DeterministicSeedGenerator(
            System.currentTimeMillis()
        );
        
        int matchIndex = 0;
        
        // Для каждой карты
        for (String map : spec.getMaps()) {
            // Для каждой пары ботов (round-robin)
            List<String> botIds = spec.getBotIds();
            for (int i = 0; i < botIds.size(); i++) {
                for (int j = i + 1; j < botIds.size(); j++) {
                    String botA = botIds.get(i);
                    String botB = botIds.get(j);
                    
                    // Повторяем матч N раз
                    for (int repeat = 0; repeat < spec.getRepeats(); repeat++) {
                        // Формат: match_{index}_{map}_{botA}_vs_{botB}
                        String matchId = String.format("match_%d_%s_%s_vs_%s", 
                                                      matchIndex, map, botA, botB);
                        
                        long seed = seedGen.generate(matchIndex++);
                        
                        MatchSpec matchSpec = new MatchSpec(
                            matchId,
                            map,
                            spec.getUnitSetId(),
                            spec.getFactions().get(0), // Пока берем первую фракцию
                            spec.getFactions().size() > 1 ? 
                                spec.getFactions().get(1) : spec.getFactions().get(0),
                            botA,
                            botB,
                            seed,
                            Map.of("maxTicks", spec.getMaxTicks())
                        );
                        
                        matchSpecs.add(matchSpec);
                    }
                }
            }
        }
        
        return matchSpecs;
    }

    /**
     * Запускает матчи параллельно.
     */
    private List<MatchResult> runMatches(List<MatchSpec> matchSpecs) {
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        
        try {
            List<Future<MatchResult>> futures = new ArrayList<>();
            
            for (MatchSpec spec : matchSpecs) {
                Future<MatchResult> future = executor.submit(() -> runSingleMatch(spec));
                futures.add(future);
            }
            
            List<MatchResult> results = new ArrayList<>();
            for (Future<MatchResult> future : futures) {
                try {
                    results.add(future.get());
                } catch (InterruptedException | ExecutionException e) {
                    log.error("Ошибка выполнения матча", e);
                }
            }
            
            return results;
        } finally {
            executor.shutdown();
        }
    }

    /**
     * Запускает один матч.
     */
    private MatchResult runSingleMatch(MatchSpec spec) {
        try {
            // Используем DummyBotController для NullEngine
            BotController botA = new DummyBotController();
            BotController botB = new DummyBotController();
            
            return engine.runMatch(spec, botA, botB);
        } catch (Exception e) {
            log.error("Ошибка запуска матча {}", spec.getMatchId(), e);
            
            // Возвращаем результат с ошибкой
            return new MatchResult(
                spec.getMatchId(),
                Winner.DRAW,
                0,
                EndReason.ERROR,
                new MatchResult.MatchStats(0, 0, 0, 0, 0, 0, 0, 0),
                List.of(e.getMessage())
            );
        }
    }

    /**
     * Результат запуска эксперимента.
     */
    public static class RunResult {
        private final ExperimentSpec spec;
        private final List<MatchResult> matches;

        public RunResult(ExperimentSpec spec, List<MatchResult> matches) {
            this.spec = spec;
            this.matches = List.copyOf(matches);
        }

        public ExperimentSpec getSpec() {
            return spec;
        }

        public List<MatchResult> getMatches() {
            return matches;
        }
    }
}


