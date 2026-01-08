package com.mycompany.rtsstand.optimizer;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Consumer;

/**
 * Отслеживание прогресса оптимизации с выводом в консоль.
 */
public class ConsoleProgressTracker implements OptimizationProgressListener {
    
    private final Consumer<String> output;
    private final int updateInterval; // обновлять каждые N оценок
    private Instant startTime;
    private int lastReportedEvaluations = 0;
    
    public ConsoleProgressTracker() {
        this(System.out::println, getDefaultUpdateInterval()); 
    }
    
    private static int getDefaultUpdateInterval() {
        // Пытаемся получить значение из System properties или возвращаем дефолт
        String interval = System.getProperty("optimizer.progress.update.interval", "10");
        try {
            return Integer.parseInt(interval);
        } catch (NumberFormatException e) {
            return 10;
        }
    }
    
    public ConsoleProgressTracker(Consumer<String> output, int updateInterval) {
        this.output = output;
        this.updateInterval = updateInterval;
    }
    
    @Override
    public void onProgress(
            int evaluations,
            int maxEvaluations,
            int paretoSize,
            double bestFairness,
            double bestDiversity,
            double bestApm,
            double bestDuration
    ) {
        if (startTime == null) {
            startTime = Instant.now();
        }
        
        // Обновляем только если прошло достаточно оценок
        if (evaluations - lastReportedEvaluations < updateInterval && evaluations < maxEvaluations) {
            return;
        }
        
        lastReportedEvaluations = evaluations;
        
        Duration elapsed = Duration.between(startTime, Instant.now());
        double progressPercent = 100.0 * evaluations / maxEvaluations;
        double evaluationsPerSecond = evaluations / Math.max(elapsed.getSeconds(), 1);
        Duration estimatedRemaining = evaluations < maxEvaluations
                ? Duration.ofSeconds((long) ((maxEvaluations - evaluations) / evaluationsPerSecond))
                : Duration.ZERO;
        
        // Компактный формат вывода - только ключевые метрики
        String progressLine = String.format(
                "⏳ [%d/%d] %.1f%% | Парето: %d | fairness=%.4f | Время: %s | Осталось: ~%s | %.1f оценок/с",
                evaluations,
                maxEvaluations,
                progressPercent,
                paretoSize,
                bestFairness,
                formatDuration(elapsed),
                formatDuration(estimatedRemaining),
                evaluationsPerSecond
        );
        
        output.accept(progressLine);
    }
    
    @Override
    public void onComplete(int finalEvaluations, int finalParetoSize) {
        if (startTime != null) {
            Duration total = Duration.between(startTime, Instant.now());
            String summary = String.format(
                    "\n✅ Оптимизация завершена: %d оценок, парето-фронт: %d решений, время: %s",
                    finalEvaluations,
                    finalParetoSize,
                    formatDuration(total)
            );
            output.accept(summary);
        }
    }
    
    private static String formatDuration(Duration duration) {
        long seconds = duration.getSeconds();
        if (seconds < 60) {
            return seconds + "с";
        } else if (seconds < 3600) {
            return String.format("%dм %dс", seconds / 60, seconds % 60);
        } else {
            long hours = seconds / 3600;
            long minutes = (seconds % 3600) / 60;
            long secs = seconds % 60;
            return String.format("%dч %dм %dс", hours, minutes, secs);
        }
    }
}

