package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для ParallelBatchRunner.
 */
class ParallelBatchRunnerTest {

    @Test
    void testInProcessMode() {
        ParallelBatchRunner runner = new ParallelBatchRunner(
                4, 
                ParallelismMode.IN_PROCESS,
                30000
        );
        
        List<MatchSpec> matchSpecs = createTestMatchSpecs(100);
        EngineProvider engineProvider = new SimpleEngineProvider();
        AsyncResultSink resultSink = new AsyncResultSink();
        
        ParallelBatchRunner.RunSummary summary = runner.runAll(
                matchSpecs, 
                engineProvider,
                resultSink
        );
        
        assertNotNull(summary);
        assertEquals(100, summary.getTotalMatches());
        assertEquals(ParallelismMode.IN_PROCESS, summary.getMode());
        assertTrue(summary.getDurationMs() >= 0);
        
        List<MatchResult> results = resultSink.getResults();
        assertEquals(100, results.size());
        
        // Проверяем, что все matchId присутствуют
        List<String> expectedMatchIds = new ArrayList<>();
        for (MatchSpec spec : matchSpecs) {
            expectedMatchIds.add(spec.getMatchId());
        }
        
        List<String> actualMatchIds = new ArrayList<>();
        for (MatchResult result : results) {
            actualMatchIds.add(result.getMatchId());
        }
        
        Collections.sort(expectedMatchIds);
        Collections.sort(actualMatchIds);
        
        assertEquals(expectedMatchIds, actualMatchIds);
    }

    @Test
    void testInProcessModeWith1000Matches() {
        ParallelBatchRunner runner = new ParallelBatchRunner(
                8, 
                ParallelismMode.IN_PROCESS,
                30000
        );
        
        List<MatchSpec> matchSpecs = createTestMatchSpecs(1000);
        EngineProvider engineProvider = new SimpleEngineProvider();
        AsyncResultSink resultSink = new AsyncResultSink();
        
        long startTime = System.currentTimeMillis();
        
        ParallelBatchRunner.RunSummary summary = runner.runAll(
                matchSpecs, 
                engineProvider,
                resultSink
        );
        
        long duration = System.currentTimeMillis() - startTime;
        
        assertNotNull(summary);
        assertEquals(1000, summary.getTotalMatches());
        
        List<MatchResult> results = resultSink.getResults();
        assertEquals(1000, results.size());
        
        // Проверяем производительность (1000 матчей на NullEngine должны выполниться быстро)
        assertTrue(duration < 10000, "1000 матчей должны выполниться менее чем за 10 секунд");
        
        System.out.println("1000 матчей выполнено за " + duration + "ms");
    }

    @Test
    void testInProcessModeNoRaceConditions() {
        // Запускаем тест несколько раз для проверки отсутствия гонок
        for (int attempt = 0; attempt < 5; attempt++) {
            ParallelBatchRunner runner = new ParallelBatchRunner(
                    16, 
                    ParallelismMode.IN_PROCESS,
                    30000
            );
            
            List<MatchSpec> matchSpecs = createTestMatchSpecs(500);
            EngineProvider engineProvider = new SimpleEngineProvider();
            AsyncResultSink resultSink = new AsyncResultSink();
            
            runner.runAll(matchSpecs, engineProvider, resultSink);
            
            List<MatchResult> results = resultSink.getResults();
            assertEquals(500, results.size(), "Попытка " + (attempt + 1));
            
            // Проверяем уникальность matchId
            long uniqueCount = results.stream()
                    .map(MatchResult::getMatchId)
                    .distinct()
                    .count();
            assertEquals(500, uniqueCount, "Попытка " + (attempt + 1));
        }
    }

    @Test
    void testProcessMode() {
        ParallelBatchRunner runner = new ParallelBatchRunner(
                2, 
                ParallelismMode.PROCESS,
                60000
        );
        
        // Интеграционный тест на небольшом количестве матчей
        List<MatchSpec> matchSpecs = createTestMatchSpecs(2);
        EngineProvider engineProvider = new SimpleEngineProvider();
        AsyncResultSink resultSink = new AsyncResultSink();
        
        ParallelBatchRunner.RunSummary summary = runner.runAll(
                matchSpecs, 
                engineProvider,
                resultSink
        );
        
        assertNotNull(summary);
        assertEquals(2, summary.getTotalMatches());
        assertEquals(ParallelismMode.PROCESS, summary.getMode());
        
        List<MatchResult> results = resultSink.getResults();
        assertEquals(2, results.size());
        
        // Проверяем, что результаты валидные
        for (MatchResult result : results) {
            assertNotNull(result.getMatchId());
            assertNotNull(result.getWinner());
            assertTrue(result.getTicks() >= 0);
        }
    }

    @Test
    void testDifferentParallelismLevels() {
        int[] parallelismLevels = {1, 2, 4, 8};
        int matchCount = 100;
        
        for (int parallelism : parallelismLevels) {
            ParallelBatchRunner runner = new ParallelBatchRunner(
                    parallelism, 
                    ParallelismMode.IN_PROCESS,
                    30000
            );
            
            List<MatchSpec> matchSpecs = createTestMatchSpecs(matchCount);
            EngineProvider engineProvider = new SimpleEngineProvider();
            AsyncResultSink resultSink = new AsyncResultSink();
            
            long startTime = System.currentTimeMillis();
            ParallelBatchRunner.RunSummary summary = runner.runAll(
                    matchSpecs, 
                    engineProvider,
                    resultSink
            );
            long duration = System.currentTimeMillis() - startTime;
            
            assertEquals(matchCount, resultSink.getResults().size());
            
            System.out.printf("Parallelism=%d: %d матчей за %dms%n", 
                             parallelism, matchCount, duration);
        }
    }

    @Test
    void testEmptyMatchList() {
        ParallelBatchRunner runner = new ParallelBatchRunner(
                4, 
                ParallelismMode.IN_PROCESS,
                30000
        );
        
        List<MatchSpec> matchSpecs = Collections.emptyList();
        EngineProvider engineProvider = new SimpleEngineProvider();
        AsyncResultSink resultSink = new AsyncResultSink();
        
        ParallelBatchRunner.RunSummary summary = runner.runAll(
                matchSpecs, 
                engineProvider,
                resultSink
        );
        
        assertEquals(0, summary.getTotalMatches());
        assertEquals(0, resultSink.getResults().size());
    }

    /**
     * Создает список тестовых MatchSpec.
     */
    private List<MatchSpec> createTestMatchSpecs(int count) {
        List<MatchSpec> specs = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            MatchSpec spec = new MatchSpec(
                    "test-match-" + i,
                    "test-map",
                    "test-unitset",
                    "faction-a",
                    "faction-b",
                    "bot-a",
                    "bot-b",
                    12345L + i,
                    Collections.emptyMap()
            );
            specs.add(spec);
        }
        
        return specs;
    }
}

