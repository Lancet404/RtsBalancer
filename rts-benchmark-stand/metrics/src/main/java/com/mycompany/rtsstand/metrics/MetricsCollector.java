package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.Winner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Сборщик метрик матчей.
 */
public class MetricsCollector {
    private static final Logger log = LoggerFactory.getLogger(MetricsCollector.class);
    private final Map<Winner, Integer> winCounts = new HashMap<>();

    /**
     * Собирает метрики из результата матча.
     * 
     * @param result результат матча
     */
    public void collect(MatchResult result) {
        log.debug("Сбор метрик для матча {}", result.getMatchId());
        Winner winner = result.getWinner();
        winCounts.put(winner, winCounts.getOrDefault(winner, 0) + 1);
    }

    /**
     * Возвращает статистику побед.
     * 
     * @return карта побед по победителям
     */
    public Map<Winner, Integer> getWinCounts() {
        return new HashMap<>(winCounts);
    }
}

