package com.mycompany.rtsstand.engine;

import com.mycompany.rtsstand.core.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для NullEngine.
 */
class NullEngineTest {

    @Test
    void testBasicMatch() throws Exception {
        NullEngine engine = new NullEngine();
        MatchSpec spec = createTestSpec(12345L);

        BotController botA = new DummyBotController();
        BotController botB = new DummyBotController();

        MatchResult result = engine.runMatch(spec, botA, botB);

        assertNotNull(result);
        assertEquals("match-test", result.getMatchId());
        assertNotNull(result.getWinner());
        assertTrue(result.getTicks() > 0);
        assertNotNull(result.getStats());
    }

    @Test
    void testDeterminism() throws Exception {
        NullEngine engine = new NullEngine();
        long seed = 42L;

        MatchSpec spec1 = createTestSpec(seed);
        MatchSpec spec2 = createTestSpec(seed);

        BotController botA1 = new DummyBotController();
        BotController botB1 = new DummyBotController();
        BotController botA2 = new DummyBotController();
        BotController botB2 = new DummyBotController();

        MatchResult result1 = engine.runMatch(spec1, botA1, botB1);
        MatchResult result2 = engine.runMatch(spec2, botA2, botB2);

        // Одинаковый seed должен давать одинаковые результаты
        assertEquals(result1.getWinner(), result2.getWinner());
        assertEquals(result1.getTicks(), result2.getTicks());
        assertEquals(result1.getEndReason(), result2.getEndReason());
        
        // Статистика тоже должна совпадать
        assertEquals(result1.getStats().getResourcesA(), result2.getStats().getResourcesA());
        assertEquals(result1.getStats().getResourcesB(), result2.getStats().getResourcesB());
        assertEquals(result1.getStats().getUnitCountA(), result2.getStats().getUnitCountA());
        assertEquals(result1.getStats().getUnitCountB(), result2.getStats().getUnitCountB());
    }

    @Test
    void testDifferentSeedsProduceDifferentResults() throws Exception {
        NullEngine engine = new NullEngine();

        MatchSpec spec1 = createTestSpec(123L);
        MatchSpec spec2 = createTestSpec(456L);

        BotController botA1 = new DummyBotController();
        BotController botB1 = new DummyBotController();
        BotController botA2 = new DummyBotController();
        BotController botB2 = new DummyBotController();

        MatchResult result1 = engine.runMatch(spec1, botA1, botB1);
        MatchResult result2 = engine.runMatch(spec2, botA2, botB2);

        // Разные seed'ы должны давать разные результаты
        // (хотя бы один параметр должен отличаться)
        boolean different = !result1.getWinner().equals(result2.getWinner()) ||
                           result1.getTicks() != result2.getTicks() ||
                           result1.getStats().getResourcesA() != result2.getStats().getResourcesA();
        
        assertTrue(different, "Разные seed'ы должны давать разные результаты");
    }

    @Test
    void testMultipleMatches() throws Exception {
        NullEngine engine = new NullEngine();
        
        // Запускаем 100 матчей быстро
        long startTime = System.currentTimeMillis();
        
        Map<Winner, Integer> winCounts = new HashMap<>();
        for (int i = 0; i < 100; i++) {
            MatchSpec spec = createTestSpec(i);
            BotController botA = new DummyBotController();
            BotController botB = new DummyBotController();
            
            MatchResult result = engine.runMatch(spec, botA, botB);
            
            assertNotNull(result);
            winCounts.merge(result.getWinner(), 1, Integer::sum);
        }
        
        long duration = System.currentTimeMillis() - startTime;
        
        // Должно работать быстро (< 1 секунда для 100 матчей)
        assertTrue(duration < 1000, 
            "100 матчей должны выполняться быстро, заняло: " + duration + "ms");
        
        // Проверяем распределение побед (должны быть все три варианта)
        assertTrue(winCounts.containsKey(Winner.A), "Должны быть победы A");
        assertTrue(winCounts.containsKey(Winner.B), "Должны быть победы B");
        // DRAW может не быть в 100 матчах из-за низкой вероятности (10%)
        
        System.out.println("Распределение побед: " + winCounts);
        System.out.println("100 матчей за " + duration + "ms");
    }

    @Test
    void testEngineMetadata() {
        NullEngine engine = new NullEngine();
        
        assertEquals("null-engine", engine.getId());
        assertEquals("1.0.0", engine.getVersion());
    }

    @Test
    void testCustomTickCount() throws Exception {
        int customTicks = 50;
        NullEngine engine = new NullEngine(customTicks, false);
        
        // Создаем spec с кастомным maxTicks в rules
        MatchSpec spec = new MatchSpec(
            "match-test",
            "map-test",
            "units-standard",
            "faction-a",
            "faction-b",
            "bot-a",
            "bot-b",
            999L,
            Map.of("maxTicks", customTicks)
        );
        BotController botA = new DummyBotController();
        BotController botB = new DummyBotController();
        
        MatchResult result = engine.runMatch(spec, botA, botB);
        
        // Количество тиков должно быть <= customTicks
        assertTrue(result.getTicks() <= customTicks,
            "Ticks=" + result.getTicks() + " должно быть <= " + customTicks);
    }

    @Test
    void testWithBotCalls() throws Exception {
        NullEngine engine = new NullEngine(10, true);
        
        MatchSpec spec = createTestSpec(777L);
        DummyBotController botA = new DummyBotController();
        DummyBotController botB = new DummyBotController();
        
        MatchResult result = engine.runMatch(spec, botA, botB);
        
        assertNotNull(result);
        // Проверяем, что боты были инициализированы и закрыты
        assertTrue(botA.isInitialized());
        assertTrue(botA.isClosed());
        assertTrue(botB.isInitialized());
        assertTrue(botB.isClosed());
    }

    @Test
    void testReproducibilityAcrossRuns() throws Exception {
        // Тест на стабильность алгоритма
        NullEngine engine = new NullEngine();
        long seed = 9999L;
        
        List<MatchResult> results = new ArrayList<>();
        for (int run = 0; run < 5; run++) {
            MatchSpec spec = createTestSpec(seed);
            BotController botA = new DummyBotController();
            BotController botB = new DummyBotController();
            
            results.add(engine.runMatch(spec, botA, botB));
        }
        
        // Все 5 запусков должны давать идентичные результаты
        MatchResult first = results.get(0);
        for (int i = 1; i < results.size(); i++) {
            MatchResult current = results.get(i);
            assertEquals(first.getWinner(), current.getWinner(), 
                "Run " + i + " должен совпадать с первым");
            assertEquals(first.getTicks(), current.getTicks(),
                "Ticks в run " + i + " должны совпадать");
        }
    }

    @Test
    void testStatsValidity() throws Exception {
        NullEngine engine = new NullEngine();
        MatchSpec spec = createTestSpec(12345L);

        BotController botA = new DummyBotController();
        BotController botB = new DummyBotController();

        MatchResult result = engine.runMatch(spec, botA, botB);
        MatchResult.MatchStats stats = result.getStats();

        // Проверяем, что статистика имеет смысл
        assertTrue(stats.getResourcesA() >= 0);
        assertTrue(stats.getResourcesB() >= 0);
        assertTrue(stats.getUnitCountA() >= 0);
        assertTrue(stats.getUnitCountB() >= 0);
        assertTrue(stats.getKillsA() >= 0);
        assertTrue(stats.getKillsB() >= 0);
        assertTrue(stats.getActionsA() >= 0);
        assertTrue(stats.getActionsB() >= 0);

        // Победитель должен иметь преимущество
        if (result.getWinner() == Winner.A) {
            assertTrue(stats.getResourcesA() >= stats.getResourcesB() ||
                      stats.getUnitCountA() >= stats.getUnitCountB(),
                "Победитель A должен иметь преимущество");
        } else if (result.getWinner() == Winner.B) {
            assertTrue(stats.getResourcesB() >= stats.getResourcesA() ||
                      stats.getUnitCountB() >= stats.getUnitCountA(),
                "Победитель B должен иметь преимущество");
        }
    }

    private MatchSpec createTestSpec(long seed) {
        return new MatchSpec(
            "match-test",
            "map-test",
            "units-standard",
            "faction-a",
            "faction-b",
            "bot-a",
            "bot-b",
            seed,
            Map.of("maxTicks", 100)
        );
    }
}

