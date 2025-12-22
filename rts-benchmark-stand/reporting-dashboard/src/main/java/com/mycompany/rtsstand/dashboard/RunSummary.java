package com.mycompany.rtsstand.dashboard;

import java.util.List;
import java.util.Map;

/**
 * Агрегаты SelfPlay результатов.
 */
public record RunSummary(
        String runId,
        int totalMatches,
        Map<String, Double> winrates,       // key: bot name, value: winrate
        Map<String, Integer> totalWins,
        double avgDuration,
        double medianDuration,
        double p95Duration,
        Map<String, Double> avgApm,         // key: bot name
        Map<String, Object> diversityMetrics,  // unit usage, strategy frequencies, etc.
        Map<String, Object> config,
        WinrateMatrixData winrateMatrix     // optional: full matrix for heatmap
) {
    /**
     * Данные winrate матрицы для dashboard heatmap.
     * 
     * Структура: Map<String, Map<String, WinrateEntry>>
     * Внешний Map: ключ - botA (строка в матрице)
     * Внутренний Map: ключ - botB (столбец в матрице)
     * WinrateEntry: winrate, wins, losses, draws, total
     */
    public record WinrateMatrixData(
            Map<String, Map<String, WinrateEntry>> matrix
    ) {}
    
    /**
     * Одна ячейка winrate матрицы.
     */
    public record WinrateEntry(
            double winrate,
            int wins,
            int losses,
            int draws,
            int total
    ) {}
}

