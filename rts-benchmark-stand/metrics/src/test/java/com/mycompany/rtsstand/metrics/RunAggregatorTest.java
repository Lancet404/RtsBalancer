package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для RunAggregator.
 */
class RunAggregatorTest {

    private final RunAggregator aggregator = new RunAggregator();

    @Test
    void testWinrateMatrix() {
        List<MatchResult> results = List.of(
                createResult("match1", Winner.A, 100),
                createResult("match2", Winner.A, 100),
                createResult("match3", Winner.B, 100)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.WinrateMatrix winrates = metrics.getWinrates();
        
        // bot-a: 2 wins, 1 loss = 2/3 = 0.67
        assertEquals(0.67, winrates.getWinrate("bot-a", "bot-b"), 0.01);
        
        // bot-b: 1 win, 2 losses = 1/3 = 0.33
        assertEquals(0.33, winrates.getWinrate("bot-b", "bot-a"), 0.01);
    }

    @Test
    void testWinrateMatrixWithSwap() {
        // Создаем матчи с учетом swap (A vs B и B vs A)
        List<MatchResult> results = List.of(
                // bot-a на позиции A
                createResult("match1", Winner.A, 100), // bot-a wins
                createResult("match2", Winner.B, 100), // bot-b wins
                // bot-a на позиции B (swap)
                createResult("match3", Winner.A, 100), // bot-b wins (A = bot-b)
                createResult("match4", Winner.B, 100)  // bot-a wins (B = bot-a)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-b", "bot-a"), // swap
                createSpec("match4", "bot-b", "bot-a")  // swap
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.WinrateMatrix winrates = metrics.getWinrates();
        
        // bot-a: 2 wins (match1, match4), 2 losses (match2, match3) = 2/4 = 0.5
        assertEquals(0.5, winrates.getWinrate("bot-a", "bot-b"), 0.01);
        
        // bot-b: 2 wins, 2 losses = 2/4 = 0.5
        assertEquals(0.5, winrates.getWinrate("bot-b", "bot-a"), 0.01);
    }

    @Test
    void testWinrateMatrixWithDraws() {
        List<MatchResult> results = List.of(
                createResult("match1", Winner.A, 100),
                createResult("match2", Winner.DRAW, 100),
                createResult("match3", Winner.B, 100),
                createResult("match4", Winner.DRAW, 100)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-a", "bot-b"),
                createSpec("match4", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.WinrateMatrix winrates = metrics.getWinrates();
        
        // bot-a: 1 win, 1 loss, 2 draws = 1/4 = 0.25
        assertEquals(0.25, winrates.getWinrate("bot-a", "bot-b"), 0.01);
        
        // bot-b: 1 win, 1 loss, 2 draws = 1/4 = 0.25
        assertEquals(0.25, winrates.getWinrate("bot-b", "bot-a"), 0.01);
    }

    @Test
    void testFairnessBalanced() {
        // Идеально сбалансированная игра: 50-50 winrate
        List<MatchResult> results = List.of(
                createResult("match1", Winner.A, 100),
                createResult("match2", Winner.B, 100)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        
        // Fairness = avg(|0.5 - 0.5|, |0.5 - 0.5|) = 0.0
        assertEquals(0.0, metrics.getFairness(), 0.01);
    }

    @Test
    void testFairnessUnbalanced() {
        // Полностью несбалансированная игра: 100-0 winrate
        List<MatchResult> results = List.of(
                createResult("match1", Winner.A, 100),
                createResult("match2", Winner.A, 100),
                createResult("match3", Winner.A, 100)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        
        // Fairness = avg(|1.0 - 0.5|, |0.0 - 0.5|) = avg(0.5, 0.5) = 0.5
        assertEquals(0.5, metrics.getFairness(), 0.01);
    }

    @Test
    void testFairnessSyntheticData() {
        // Синтетические данные: 3 бота с разными winrates
        List<MatchResult> results = new ArrayList<>();
        List<MatchSpec> specs = new ArrayList<>();
        
        // bot-a vs bot-b: 70-30
        for (int i = 0; i < 7; i++) {
            results.add(createResult("match-a-b-" + i, Winner.A, 100));
            specs.add(createSpec("match-a-b-" + i, "bot-a", "bot-b"));
        }
        for (int i = 0; i < 3; i++) {
            results.add(createResult("match-a-b-w-" + i, Winner.B, 100));
            specs.add(createSpec("match-a-b-w-" + i, "bot-a", "bot-b"));
        }
        
        // bot-b vs bot-c: 50-50
        for (int i = 0; i < 5; i++) {
            results.add(createResult("match-b-c-" + i, Winner.A, 100));
            specs.add(createSpec("match-b-c-" + i, "bot-b", "bot-c"));
        }
        for (int i = 0; i < 5; i++) {
            results.add(createResult("match-b-c-w-" + i, Winner.B, 100));
            specs.add(createSpec("match-b-c-w-" + i, "bot-b", "bot-c"));
        }
        
        // bot-a vs bot-c: 60-40
        for (int i = 0; i < 6; i++) {
            results.add(createResult("match-a-c-" + i, Winner.A, 100));
            specs.add(createSpec("match-a-c-" + i, "bot-a", "bot-c"));
        }
        for (int i = 0; i < 4; i++) {
            results.add(createResult("match-a-c-w-" + i, Winner.B, 100));
            specs.add(createSpec("match-a-c-w-" + i, "bot-a", "bot-c"));
        }
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        
        // Fairness = avg(|0.7-0.5|, |0.3-0.5|, |0.5-0.5|, |0.5-0.5|, |0.6-0.5|, |0.4-0.5|)
        //          = avg(0.2, 0.2, 0.0, 0.0, 0.1, 0.1)
        //          = 0.6 / 6 = 0.1
        assertEquals(0.1, metrics.getFairness(), 0.01);
    }

    @Test
    void testDurationStats() {
        List<MatchResult> results = List.of(
                createResult("match1", Winner.A, 100),
                createResult("match2", Winner.A, 200),
                createResult("match3", Winner.A, 150),
                createResult("match4", Winner.A, 300),
                createResult("match5", Winner.A, 250)
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-a", "bot-b"),
                createSpec("match4", "bot-a", "bot-b"),
                createSpec("match5", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.DurationStats stats = metrics.getDurationStats();
        
        // avg = (100+200+150+300+250)/5 = 200
        assertEquals(200.0, stats.getAvg(), 0.01);
        
        // sorted: [100, 150, 200, 250, 300], median = 200
        assertEquals(200, stats.getMedian());
        
        // p95 = 95% * 5 = 4.75 -> index 4 -> 300
        assertEquals(300, stats.getP95());
    }

    @Test
    void testApmStats() {
        List<MatchResult> results = List.of(
                createResultWithActions("match1", Winner.A, 100, 100, 50),  // apmA=1000, apmB=500
                createResultWithActions("match2", Winner.A, 100, 200, 100), // apmA=2000, apmB=1000
                createResultWithActions("match3", Winner.A, 100, 150, 75)   // apmA=1500, apmB=750
        );
        
        List<MatchSpec> specs = List.of(
                createSpec("match1", "bot-a", "bot-b"),
                createSpec("match2", "bot-a", "bot-b"),
                createSpec("match3", "bot-a", "bot-b")
        );
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.ApmStats stats = metrics.getApmStats();
        
        // avgApmA = (1000+2000+1500)/3 = 1500
        assertEquals(1500.0, stats.getAvgApmA(), 0.01);
        
        // avgApmB = (500+1000+750)/3 = 750
        assertEquals(750.0, stats.getAvgApmB(), 0.01);
        
        // maxApmA = 2000
        assertEquals(2000.0, stats.getMaxApmA(), 0.01);
        
        // maxApmB = 1000
        assertEquals(1000.0, stats.getMaxApmB(), 0.01);
    }

    @Test
    void testDiversityMetrics() {
        List<MatchResult> results = List.of(createResult("match1", Winner.A, 100));
        List<MatchSpec> specs = List.of(createSpec("match1", "bot-a", "bot-b"));
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        RunAggregator.DiversityMetrics diversity = metrics.getDiversity();
        
        // Пока заглушка
        assertEquals(0.0, diversity.getScore());
        assertEquals("not_implemented", diversity.getStatus());
    }

    @Test
    void testEmptyResults() {
        List<MatchResult> results = Collections.emptyList();
        List<MatchSpec> specs = Collections.emptyList();
        
        RunAggregator.AggregatedMetrics metrics = aggregator.aggregate(results, specs);
        
        assertEquals(0.0, metrics.getFairness());
        assertEquals(0.0, metrics.getDurationStats().getAvg());
        assertEquals(0, metrics.getDurationStats().getMedian());
        assertEquals(0, metrics.getDurationStats().getP95());
    }

    // Helper methods

    private MatchResult createResult(String matchId, Winner winner, int ticks) {
        return createResultWithActions(matchId, winner, ticks, 50, 50);
    }

    private MatchResult createResultWithActions(
            String matchId, Winner winner, int ticks, int actionsA, int actionsB) {
        return new MatchResult(
                matchId,
                winner,
                ticks,
                EndReason.VICTORY,
                new MatchResult.MatchStats(100, 100, 10, 10, 5, 5, actionsA, actionsB),
                Collections.emptyList()
        );
    }

    private MatchSpec createSpec(String matchId, String botA, String botB) {
        return new MatchSpec(
                matchId,
                "test-map",
                "test-unitset",
                "faction-a",
                "faction-b",
                botA,
                botB,
                12345L,
                Collections.emptyMap()
        );
    }
}

