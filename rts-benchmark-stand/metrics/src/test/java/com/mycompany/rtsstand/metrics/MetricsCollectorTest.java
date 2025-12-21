package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.*;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для MetricsCollector.
 */
class MetricsCollectorTest {

    @Test
    void testMetricsCollection() {
        MetricsCollector collector = new MetricsCollector();
        
        MatchResult result = createTestResult(Winner.A);
        collector.collect(result);
        
        Map<Winner, Integer> winCounts = collector.getWinCounts();
        assertNotNull(winCounts);
        assertEquals(1, winCounts.get(Winner.A));
    }

    @Test
    void testMultipleWins() {
        MetricsCollector collector = new MetricsCollector();
        
        collector.collect(createTestResult(Winner.A));
        collector.collect(createTestResult(Winner.A));
        collector.collect(createTestResult(Winner.B));
        collector.collect(createTestResult(Winner.DRAW));
        
        Map<Winner, Integer> winCounts = collector.getWinCounts();
        assertEquals(2, winCounts.get(Winner.A));
        assertEquals(1, winCounts.get(Winner.B));
        assertEquals(1, winCounts.get(Winner.DRAW));
    }

    private MatchResult createTestResult(Winner winner) {
        MatchResult.MatchStats stats = new MatchResult.MatchStats(
            100, 50, 5, 3, 2, 1, 50, 30
        );
        return new MatchResult(
            UUID.randomUUID().toString(),
            winner,
            100,
            EndReason.VICTORY,
            stats,
            null
        );
    }
}

