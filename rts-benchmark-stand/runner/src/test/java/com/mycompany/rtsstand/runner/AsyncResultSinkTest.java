package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.EndReason;
import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.Winner;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для AsyncResultSink.
 */
class AsyncResultSinkTest {

    @Test
    void testBasicFunctionality() throws InterruptedException {
        AsyncResultSink sink = new AsyncResultSink();
        
        MatchResult result1 = createTestResult("match1");
        MatchResult result2 = createTestResult("match2");
        MatchResult result3 = createTestResult("match3");
        
        sink.onMatchResult(result1);
        sink.onMatchResult(result2);
        sink.onMatchResult(result3);
        
        sink.close();
        
        List<MatchResult> results = sink.getResults();
        assertEquals(3, results.size());
        assertTrue(results.contains(result1));
        assertTrue(results.contains(result2));
        assertTrue(results.contains(result3));
    }

    @Test
    void testThreadSafety() throws InterruptedException {
        AsyncResultSink sink = new AsyncResultSink();
        int threadsCount = 10;
        int resultsPerThread = 100;
        
        ExecutorService executor = Executors.newFixedThreadPool(threadsCount);
        CountDownLatch latch = new CountDownLatch(threadsCount);
        
        // Запускаем несколько потоков, каждый добавляет результаты
        for (int t = 0; t < threadsCount; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    for (int i = 0; i < resultsPerThread; i++) {
                        String matchId = String.format("thread%d-match%d", threadId, i);
                        MatchResult result = createTestResult(matchId);
                        sink.onMatchResult(result);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        // Ждем завершения всех потоков
        assertTrue(latch.await(5, TimeUnit.SECONDS));
        
        executor.shutdown();
        sink.close();
        
        // Проверяем, что все результаты собраны
        List<MatchResult> results = sink.getResults();
        assertEquals(threadsCount * resultsPerThread, results.size());
        
        // Проверяем уникальность matchId
        List<String> matchIds = new ArrayList<>();
        for (MatchResult result : results) {
            matchIds.add(result.getMatchId());
        }
        assertEquals(matchIds.size(), matchIds.stream().distinct().count());
    }

    @Test
    void testHighLoad() throws InterruptedException {
        AsyncResultSink sink = new AsyncResultSink(1000);
        int totalResults = 10000;
        
        ExecutorService executor = Executors.newFixedThreadPool(20);
        
        for (int i = 0; i < totalResults; i++) {
            final int index = i;
            executor.submit(() -> {
                MatchResult result = createTestResult("match" + index);
                sink.onMatchResult(result);
            });
        }
        
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        
        sink.close();
        
        List<MatchResult> results = sink.getResults();
        assertEquals(totalResults, results.size());
    }

    @Test
    void testResultOrdering() throws InterruptedException {
        AsyncResultSink sink = new AsyncResultSink();
        
        // Добавляем результаты последовательно
        List<MatchResult> expectedOrder = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            MatchResult result = createTestResult("match" + i);
            expectedOrder.add(result);
            sink.onMatchResult(result);
        }
        
        sink.close();
        
        List<MatchResult> results = sink.getResults();
        
        // Проверяем, что порядок сохранен
        assertEquals(expectedOrder.size(), results.size());
        for (int i = 0; i < expectedOrder.size(); i++) {
            assertEquals(expectedOrder.get(i).getMatchId(), results.get(i).getMatchId());
        }
    }

    @Test
    void testCloseTwice() {
        AsyncResultSink sink = new AsyncResultSink();
        
        sink.onMatchResult(createTestResult("match1"));
        sink.close();
        
        // Повторный вызов close() не должен вызывать проблем
        assertDoesNotThrow(() -> sink.close());
    }

    @Test
    void testAfterClose() {
        AsyncResultSink sink = new AsyncResultSink();
        
        sink.onMatchResult(createTestResult("match1"));
        sink.close();
        
        // Попытка добавить результат после close() должна бросить исключение
        assertThrows(IllegalStateException.class, () -> {
            sink.onMatchResult(createTestResult("match2"));
        });
    }

    @Test
    void testGetResultsBeforeClose() throws InterruptedException {
        AsyncResultSink sink = new AsyncResultSink();
        
        sink.onMatchResult(createTestResult("match1"));
        
        // Даем время писателю обработать результат
        Thread.sleep(50);
        
        // getResults() до close() должен работать, но с предупреждением
        List<MatchResult> results = sink.getResults();
        assertEquals(1, results.size());
        
        sink.close();
    }

    /**
     * Вспомогательный метод для создания тестового результата.
     */
    private MatchResult createTestResult(String matchId) {
        return new MatchResult(
                matchId,
                Winner.A,
                100,
                EndReason.VICTORY,
                new MatchResult.MatchStats(500, 300, 10, 5, 3, 7, 50, 40),
                Collections.emptyList()
        );
    }
}

