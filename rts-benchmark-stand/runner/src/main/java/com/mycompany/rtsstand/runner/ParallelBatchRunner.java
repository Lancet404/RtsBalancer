package com.mycompany.rtsstand.runner;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mycompany.rtsstand.core.*;
import static com.mycompany.rtsstand.core.ParallelismMode.*;
import com.mycompany.rtsstand.engine.BotController;
import com.mycompany.rtsstand.engine.DummyBotController;
import com.mycompany.rtsstand.engine.GameEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Продвинутый batch runner с поддержкой параллельного выполнения матчей.
 * 
 * Поддерживает два режима:
 * - IN_PROCESS: все матчи выполняются в текущем JVM процессе
 * - PROCESS: каждый матч запускается в отдельном Java-процессе
 */
public class ParallelBatchRunner {
    private static final Logger log = LoggerFactory.getLogger(ParallelBatchRunner.class);
    private static final long DEFAULT_MATCH_TIMEOUT_MS = 300_000; // 5 минут
    
    private final int parallelism;
    private final ParallelismMode mode;
    private final long matchTimeoutMs;
    
    /**
     * Создает ParallelBatchRunner.
     * 
     * @param parallelism количество параллельных worker'ов
     * @param mode режим параллельности
     * @param matchTimeoutMs таймаут на один матч (мс)
     */
    public ParallelBatchRunner(int parallelism, ParallelismMode mode, long matchTimeoutMs) {
        this.parallelism = Math.max(1, parallelism);
        this.mode = Objects.requireNonNull(mode, "mode не может быть null");
        this.matchTimeoutMs = matchTimeoutMs > 0 ? matchTimeoutMs : DEFAULT_MATCH_TIMEOUT_MS;
    }
    
    /**
     * Создает ParallelBatchRunner с настройками по умолчанию.
     */
    public ParallelBatchRunner(int parallelism, ParallelismMode mode) {
        this(parallelism, mode, DEFAULT_MATCH_TIMEOUT_MS);
    }
    
    /**
     * Запускает все матчи и собирает результаты.
     * 
     * @param matchSpecs список спецификаций матчей
     * @param engineProvider провайдер движков
     * @param resultSink приёмник результатов
     * @return сводка выполнения
     */
    public RunSummary runAll(
            List<MatchSpec> matchSpecs,
            EngineProvider engineProvider,
            ResultSink resultSink) {
        
        Objects.requireNonNull(matchSpecs, "matchSpecs не может быть null");
        Objects.requireNonNull(engineProvider, "engineProvider не может быть null");
        Objects.requireNonNull(resultSink, "resultSink не может быть null");
        
        log.info("Запуск {} матчей (режим: {}, parallelism: {}, timeout: {}ms)", 
                matchSpecs.size(), mode, parallelism, matchTimeoutMs);
        
        long startTime = System.currentTimeMillis();
        
        try {
            switch (mode) {
                case IN_PROCESS:
                    runInProcess(matchSpecs, engineProvider, resultSink);
                    break;
                case PROCESS:
                    runInSeparateProcesses(matchSpecs, engineProvider, resultSink);
                    break;
                default:
                    throw new IllegalStateException("Неподдерживаемый режим: " + mode);
            }
        } finally {
            resultSink.close();
        }
        
        long duration = System.currentTimeMillis() - startTime;
        
        log.info("Завершено {} матчей за {}ms", matchSpecs.size(), duration);
        
        return new RunSummary(matchSpecs.size(), duration, mode);
    }
    
    /**
     * Выполняет матчи в текущем процессе с помощью ExecutorService.
     */
    private void runInProcess(
            List<MatchSpec> matchSpecs,
            EngineProvider engineProvider,
            ResultSink resultSink) {
        
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        
        try {
            List<Future<?>> futures = new ArrayList<>();
            
            for (MatchSpec matchSpec : matchSpecs) {
                Future<?> future = executor.submit(() -> {
                    try {
                        MatchResult result = runSingleMatchInProcess(matchSpec, engineProvider);
                        resultSink.onMatchResult(result);
                    } catch (Exception e) {
                        log.error("Ошибка выполнения матча {}", matchSpec.getMatchId(), e);
                        MatchResult errorResult = createErrorResult(matchSpec, e);
                        resultSink.onMatchResult(errorResult);
                    }
                });
                futures.add(future);
            }
            
            // Ждем завершения всех задач
            for (Future<?> future : futures) {
                try {
                    future.get(matchTimeoutMs, TimeUnit.MILLISECONDS);
                } catch (TimeoutException e) {
                    log.error("Таймаут матча");
                    future.cancel(true);
                } catch (InterruptedException | ExecutionException e) {
                    log.error("Ошибка выполнения матча", e);
                }
            }
            
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
    
    /**
     * Выполняет один матч в текущем процессе.
     */
    private MatchResult runSingleMatchInProcess(
            MatchSpec matchSpec,
            EngineProvider engineProvider) throws Exception {
        
        // Используем "null-engine" для тестирования
        GameEngine engine = engineProvider.getEngine("null-engine");
        BotController botA = new DummyBotController();
        BotController botB = new DummyBotController();
        
        return engine.runMatch(matchSpec, botA, botB);
    }
    
    /**
     * Выполняет матчи в отдельных Java-процессах.
     */
    private void runInSeparateProcesses(
            List<MatchSpec> matchSpecs,
            EngineProvider engineProvider,
            ResultSink resultSink) {
        
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        
        try {
            List<Future<?>> futures = new ArrayList<>();
            
            for (MatchSpec matchSpec : matchSpecs) {
                Future<?> future = executor.submit(() -> {
                    try {
                        MatchResult result = runSingleMatchInSeparateProcess(matchSpec);
                        resultSink.onMatchResult(result);
                    } catch (Exception e) {
                        log.error("Ошибка запуска процесса для матча {}", matchSpec.getMatchId(), e);
                        MatchResult errorResult = createErrorResult(matchSpec, e);
                        resultSink.onMatchResult(errorResult);
                    }
                });
                futures.add(future);
            }
            
            // Ждем завершения всех процессов
            for (Future<?> future : futures) {
                try {
                    future.get(matchTimeoutMs + 10000, TimeUnit.MILLISECONDS);
                } catch (TimeoutException e) {
                    log.error("Таймаут процесса матча");
                    future.cancel(true);
                } catch (InterruptedException | ExecutionException e) {
                    log.error("Ошибка выполнения процесса матча", e);
                }
            }
            
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
    
    /**
     * Выполняет один матч в отдельном процессе.
     */
    private MatchResult runSingleMatchInSeparateProcess(MatchSpec matchSpec) throws Exception {
        // Получаем classpath текущего процесса
        String classpath = System.getProperty("java.class.path");
        String javaHome = System.getProperty("java.home");
        String javaBin = javaHome + File.separator + "bin" + File.separator + "java";
        
        // Создаем команду для запуска worker процесса
        ProcessBuilder processBuilder = new ProcessBuilder(
                javaBin,
                "-cp", classpath,
                "com.mycompany.rtsstand.runner.WorkerMain"
        );
        
        processBuilder.redirectErrorStream(false);
        
        Process process = processBuilder.start();
        
        try {
            // Отправляем MatchSpec в stdin
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            
            try (OutputStream os = process.getOutputStream();
                 OutputStreamWriter writer = new OutputStreamWriter(os)) {
                String matchSpecJson = mapper.writeValueAsString(matchSpec);
                writer.write(matchSpecJson);
            }
            
            // Ждем завершения процесса с таймаутом
            boolean completed = process.waitFor(matchTimeoutMs, TimeUnit.MILLISECONDS);
            
            if (!completed) {
                process.destroyForcibly();
                log.error("Таймаут процесса для матча {}", matchSpec.getMatchId());
                return createTimeoutResult(matchSpec);
            }
            
            int exitCode = process.exitValue();
            
            if (exitCode != 0) {
                // Читаем stderr для ошибок
                String stderr = readStream(process.getErrorStream());
                log.error("Worker процесс завершился с кодом {} для матча {}: {}", 
                         exitCode, matchSpec.getMatchId(), stderr);
                throw new RuntimeException("Worker процесс завершился с кодом " + exitCode);
            }
            
            // Читаем MatchResult из stdout
            String stdout = readStream(process.getInputStream());
            return mapper.readValue(stdout, MatchResult.class);
            
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw e;
        }
    }
    
    /**
     * Читает содержимое InputStream в строку.
     */
    private String readStream(InputStream inputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            StringBuilder result = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line).append('\n');
            }
            return result.toString();
        }
    }
    
    /**
     * Создает результат с ошибкой.
     */
    private MatchResult createErrorResult(MatchSpec matchSpec, Exception e) {
        return new MatchResult(
                matchSpec.getMatchId(),
                Winner.DRAW,
                0,
                EndReason.ERROR,
                new MatchResult.MatchStats(0, 0, 0, 0, 0, 0, 0, 0),
                List.of(e.getMessage() != null ? e.getMessage() : e.getClass().getName())
        );
    }
    
    /**
     * Создает результат с таймаутом.
     */
    private MatchResult createTimeoutResult(MatchSpec matchSpec) {
        return new MatchResult(
                matchSpec.getMatchId(),
                Winner.DRAW,
                0,
                EndReason.MAX_TICKS_REACHED,
                new MatchResult.MatchStats(0, 0, 0, 0, 0, 0, 0, 0),
                List.of("Match timeout exceeded: " + matchTimeoutMs + "ms")
        );
    }
    
    /**
     * Сводка выполнения матчей.
     */
    public static class RunSummary {
        private final int totalMatches;
        private final long durationMs;
        private final ParallelismMode mode;
        
        public RunSummary(int totalMatches, long durationMs, ParallelismMode mode) {
            this.totalMatches = totalMatches;
            this.durationMs = durationMs;
            this.mode = mode;
        }
        
        public int getTotalMatches() {
            return totalMatches;
        }
        
        public long getDurationMs() {
            return durationMs;
        }
        
        public ParallelismMode getMode() {
            return mode;
        }
        
        @Override
        public String toString() {
            return String.format("RunSummary{matches=%d, duration=%dms, mode=%s}",
                    totalMatches, durationMs, mode);
        }
    }
}

