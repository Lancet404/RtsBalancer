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
        Map<String, Object> config
) {
}

