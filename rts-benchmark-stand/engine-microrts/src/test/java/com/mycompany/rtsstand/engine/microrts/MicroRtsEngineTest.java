package com.mycompany.rtsstand.engine.microrts;

import com.mycompany.rtsstand.core.*;
import com.mycompany.rtsstand.engine.DummyBotController;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для MicroRtsEngine.
 */
class MicroRtsEngineTest {

    @Test
    void testEngineMetadata() {
        MicroRtsEngine engine = new MicroRtsEngine();
        
        assertEquals("microrts", engine.getId());
        assertNotNull(engine.getVersion());
        assertTrue(engine.getVersion().contains("1.0"));
    }

    @Test
    void testFallbackMatch() throws Exception {
        MicroRtsEngine engine = new MicroRtsEngine();
        engine.setBotSpecs(java.util.List.of(
                new BotSpec("RandomBiased", BotType.BUILTIN, "RandomBiased", null, new BotSpec.BotLimits(10, 10)),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, new BotSpec.BotLimits(10, 10))
        ));
        
        MatchSpec spec = new MatchSpec(
                "test-match",
                "bases8x8",
                "default",
                "rush",
                "rush",
                "RandomBiased",
                "LightRush",
                12345L,
                java.util.Map.of("maxTicks", 300)
        );
        
        DummyBotController botA = new DummyBotController();
        DummyBotController botB = new DummyBotController();
        
        MatchResult result = engine.runMatch(spec, botA, botB);
        
        assertNotNull(result);
        assertEquals("test-match", result.getMatchId());
        assertNotNull(result.getWinner());
        assertTrue(result.getTicks() > 0);
        assertTrue(result.getTicks() <= 300);
        assertNotNull(result.getEndReason());
        assertNotNull(result.getStats());
        assertTrue(result.getErrors().isEmpty());
    }

    @Test
    void testDeterminism() throws Exception {
        MicroRtsEngine engine = new MicroRtsEngine();
        engine.setBotSpecs(java.util.List.of(
                new BotSpec("WorkerRush", BotType.BUILTIN, "WorkerRush", null, new BotSpec.BotLimits(10, 10)),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, new BotSpec.BotLimits(10, 10))
        ));
        
        MatchSpec spec = new MatchSpec(
                "test-determinism",
                "bases8x8",
                "default",
                "rush",
                "rush",
                "WorkerRush",
                "LightRush",
                99999L,  // фиксированный seed
                java.util.Map.of("maxTicks", 500)
        );
        
        DummyBotController botA1 = new DummyBotController();
        DummyBotController botB1 = new DummyBotController();
        MatchResult result1 = engine.runMatch(spec, botA1, botB1);
        
        DummyBotController botA2 = new DummyBotController();
        DummyBotController botB2 = new DummyBotController();
        MatchResult result2 = engine.runMatch(spec, botA2, botB2);
        
        // При одинаковом seed результаты должны быть идентичны
        assertEquals(result1.getWinner(), result2.getWinner());
        assertEquals(result1.getTicks(), result2.getTicks());
        assertEquals(result1.getStats().getResourcesA(), result2.getStats().getResourcesA());
        assertEquals(result1.getStats().getResourcesB(), result2.getStats().getResourcesB());
    }

    @Test
    void testMultipleMatches() throws Exception {
        MicroRtsEngine engine = new MicroRtsEngine();
        engine.setBotSpecs(java.util.List.of(
                new BotSpec("WorkerRush", BotType.BUILTIN, "WorkerRush", null, new BotSpec.BotLimits(10, 10)),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, new BotSpec.BotLimits(10, 10))
        ));
        
        // Запускаем 20 матчей для проверки стабильности
        for (int i = 0; i < 20; i++) {
            MatchSpec spec = new MatchSpec(
                    "test-match-" + i,
                    "bases8x8",
                    "default",
                    "rush",
                    "rush",
                    "WorkerRush",
                    "LightRush",
                    12345L + i,
                    java.util.Map.of("maxTicks", 500)
            );
            
            DummyBotController botA = new DummyBotController();
            DummyBotController botB = new DummyBotController();
            
            MatchResult result = engine.runMatch(spec, botA, botB);
            
            assertNotNull(result);
            assertEquals("test-match-" + i, result.getMatchId());
            assertTrue(result.getTicks() > 0);
        }
    }

    @Test
    void testDifferentSeeds() throws Exception {
        MicroRtsEngine engine = new MicroRtsEngine();
        engine.setBotSpecs(java.util.List.of(
                new BotSpec("WorkerRush", BotType.BUILTIN, "WorkerRush", null, new BotSpec.BotLimits(10, 10)),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, new BotSpec.BotLimits(10, 10))
        ));
        
        MatchSpec spec1 = new MatchSpec(
                "test-seed-1",
                "bases8x8",
                "default",
                "rush",
                "rush",
                "WorkerRush",
                "LightRush",
                11111L,
                java.util.Map.of("maxTicks", 500)
        );
        
        MatchSpec spec2 = new MatchSpec(
                "test-seed-2",
                "bases8x8",
                "default",
                "rush",
                "rush",
                "WorkerRush",
                "LightRush",
                22222L,
                java.util.Map.of("maxTicks", 500)
        );
        
        DummyBotController botA1 = new DummyBotController();
        DummyBotController botB1 = new DummyBotController();
        MatchResult result1 = engine.runMatch(spec1, botA1, botB1);
        
        DummyBotController botA2 = new DummyBotController();
        DummyBotController botB2 = new DummyBotController();
        MatchResult result2 = engine.runMatch(spec2, botA2, botB2);
        
        // Разные seed'ы могут давать разные результаты
        // (но не обязательно, поэтому просто проверяем что оба работают)
        assertNotNull(result1);
        assertNotNull(result2);
    }

    @Test
    void testStatsPresent() throws Exception {
        MicroRtsEngine engine = new MicroRtsEngine();
        engine.setBotSpecs(java.util.List.of(
                new BotSpec("WorkerRush", BotType.BUILTIN, "WorkerRush", null, new BotSpec.BotLimits(10, 10)),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, new BotSpec.BotLimits(10, 10))
        ));
        
        MatchSpec spec = new MatchSpec(
                "test-stats",
                "bases8x8",
                "default",
                "rush",
                "rush",
                "WorkerRush",
                "LightRush",
                12345L,
                java.util.Map.of("maxTicks", 500)
        );
        
        DummyBotController botA = new DummyBotController();
        DummyBotController botB = new DummyBotController();
        
        MatchResult result = engine.runMatch(spec, botA, botB);
        
        MatchResult.MatchStats stats = result.getStats();
        assertNotNull(stats);
        
        // В fallback режиме все статистики должны быть >= 0
        assertTrue(stats.getResourcesA() >= 0);
        assertTrue(stats.getResourcesB() >= 0);
        assertTrue(stats.getUnitCountA() >= 0);
        assertTrue(stats.getUnitCountB() >= 0);
        assertTrue(stats.getKillsA() >= 0);
        assertTrue(stats.getKillsB() >= 0);
        assertTrue(stats.getActionsA() >= 0);
        assertTrue(stats.getActionsB() >= 0);
    }
}
