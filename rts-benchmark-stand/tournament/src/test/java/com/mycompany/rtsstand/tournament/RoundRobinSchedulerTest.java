package com.mycompany.rtsstand.tournament;

import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.MatchSpec;
import com.mycompany.rtsstand.core.SeedPolicy;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для RoundRobinScheduler.
 */
class RoundRobinSchedulerTest {

    /**
     * Тест: количество матчей корректно вычисляется.
     */
    @Test
    void testMatchCountCalculation() {
        // 3 бота, 2 карты, 2 фракции, 2 повтора
        // Пары ботов: 3 (bot1-bot2, bot1-bot3, bot2-bot3)
        // Пары фракций: 4 (все комбинации 2x2)
        // Ожидаемо: 2 maps × 4 factionPairs × 3 botPairs × 2 repeats × 2 swap = 96
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2", "bot3"),
                List.of("map1", "map2"),
                List.of("faction1", "faction2"),
                2
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        
        int expected = scheduler.calculateExpectedMatchCount();
        List<MatchSpec> matches = scheduler.generateMatches();
        
        assertEquals(96, expected, "Неверное вычисление ожидаемого количества");
        assertEquals(expected, matches.size(), "Фактическое количество не совпадает с ожидаемым");
    }

    /**
     * Тест: swap версии матчей генерируются.
     */
    @Test
    void testSwapMatchesGenerated() {
        ExperimentSpec spec = createSpec(
                List.of("bot-a", "bot-b"),
                List.of("map-1"),
                List.of("faction-x"),
                1
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // Ожидаем 2 матча: прямой и swap
        assertEquals(2, matches.size(), "Должно быть 2 матча (прямой + swap)");
        
        MatchSpec direct = matches.get(0);
        MatchSpec swap = matches.get(1);
        
        // Проверяем, что боты поменялись местами
        assertEquals(direct.getBotA(), swap.getBotB(), "Боты должны быть swap'нуты");
        assertEquals(direct.getBotB(), swap.getBotA(), "Боты должны быть swap'нуты");
        
        // matchId должны быть разными
        assertNotEquals(direct.getMatchId(), swap.getMatchId(), "matchId должны различаться");
        
        // seed должны быть разными (разные matchIndex)
        assertNotEquals(direct.getSeed(), swap.getSeed(), "seed должны различаться");
    }

    /**
     * Тест: matchId стабильный и детерминированный.
     */
    @Test
    void testMatchIdStability() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2"),
                List.of("map1"),
                List.of("faction1"),
                1
        );
        
        // Генерируем матчи дважды с одинаковым baseSeed
        RoundRobinScheduler scheduler1 = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches1 = scheduler1.generateMatches();
        
        RoundRobinScheduler scheduler2 = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches2 = scheduler2.generateMatches();
        
        // matchId должны быть идентичными
        assertEquals(matches1.size(), matches2.size());
        for (int i = 0; i < matches1.size(); i++) {
            assertEquals(matches1.get(i).getMatchId(), matches2.get(i).getMatchId(),
                    "matchId должны быть детерминированными");
            assertEquals(matches1.get(i).getSeed(), matches2.get(i).getSeed(),
                    "seed должны быть детерминированными");
        }
    }

    /**
     * Тест: matchId уникальны.
     */
    @Test
    void testMatchIdUniqueness() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2", "bot3"),
                List.of("map1", "map2"),
                List.of("faction1", "faction2"),
                3
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        Set<String> matchIds = matches.stream()
                .map(MatchSpec::getMatchId)
                .collect(Collectors.toSet());
        
        assertEquals(matches.size(), matchIds.size(), 
                "Все matchId должны быть уникальными");
    }

    /**
     * Тест: все пары ботов участвуют в матчах.
     */
    @Test
    void testAllBotPairsIncluded() {
        List<String> bots = List.of("bot1", "bot2", "bot3");
        ExperimentSpec spec = createSpec(
                bots,
                List.of("map1"),
                List.of("faction1"),
                1
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // Собираем все пары ботов (без учета порядка)
        Set<String> botPairs = new HashSet<>();
        for (MatchSpec match : matches) {
            String pair = match.getBotA().compareTo(match.getBotB()) < 0
                    ? match.getBotA() + "-" + match.getBotB()
                    : match.getBotB() + "-" + match.getBotA();
            botPairs.add(pair);
        }
        
        // Ожидаем 3 уникальные пары: bot1-bot2, bot1-bot3, bot2-bot3
        Set<String> expected = Set.of("bot1-bot2", "bot1-bot3", "bot2-bot3");
        assertEquals(expected, botPairs, "Все пары ботов должны участвовать");
    }

    /**
     * Тест: SeedPolicy FIXED - все seed'ы одинаковые.
     */
    @Test
    void testFixedSeedPolicy() {
        ExperimentSpec spec = createSpecWithSeedPolicy(
                List.of("bot1", "bot2"),
                List.of("map1"),
                List.of("faction1"),
                2,
                SeedPolicy.FIXED
        );
        
        long baseSeed = 12345L;
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, baseSeed);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // Все seed'ы должны быть равны baseSeed
        for (MatchSpec match : matches) {
            assertEquals(baseSeed, match.getSeed(), 
                    "При FIXED seedPolicy все seed'ы должны быть равны baseSeed");
        }
    }

    /**
     * Тест: SeedPolicy DETERMINISTIC - seed'ы уникальны и детерминированы.
     */
    @Test
    void testDeterministicSeedPolicy() {
        ExperimentSpec spec = createSpecWithSeedPolicy(
                List.of("bot1", "bot2"),
                List.of("map1"),
                List.of("faction1"),
                2,
                SeedPolicy.DETERMINISTIC
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // Все seed'ы должны быть уникальны
        Set<Long> seeds = matches.stream()
                .map(MatchSpec::getSeed)
                .collect(Collectors.toSet());
        
        assertEquals(matches.size(), seeds.size(), 
                "При DETERMINISTIC seedPolicy все seed'ы должны быть уникальны");
        
        // Проверяем детерминированность
        RoundRobinScheduler scheduler2 = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches2 = scheduler2.generateMatches();
        
        for (int i = 0; i < matches.size(); i++) {
            assertEquals(matches.get(i).getSeed(), matches2.get(i).getSeed(),
                    "Seed'ы должны быть детерминированными");
        }
    }

    /**
     * Тест: одна фракция - генерируется пара (faction, faction).
     */
    @Test
    void testSingleFaction() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2"),
                List.of("map1"),
                List.of("faction-only"),
                1
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // 1 пара ботов × 1 карта × 1 пара фракций × 1 повтор × 2 swap = 2
        assertEquals(2, matches.size());
        
        // Обе фракции должны быть одинаковыми
        for (MatchSpec match : matches) {
            assertEquals("faction-only", match.getFactionA());
            assertEquals("faction-only", match.getFactionB());
        }
    }

    /**
     * Тест: несколько карт учитываются.
     */
    @Test
    void testMultipleMaps() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2"),
                List.of("map-a", "map-b", "map-c"),
                List.of("faction1"),
                1
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // 1 пара ботов × 3 карты × 1 пара фракций × 1 повтор × 2 swap = 6
        assertEquals(6, matches.size());
        
        // Проверяем, что все карты представлены
        Set<String> maps = matches.stream()
                .map(MatchSpec::getMapId)
                .collect(Collectors.toSet());
        
        assertEquals(Set.of("map-a", "map-b", "map-c"), maps, 
                "Все карты должны быть представлены");
    }

    /**
     * Тест: повторы генерируются.
     */
    @Test
    void testRepeats() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2"),
                List.of("map1"),
                List.of("faction1"),
                5  // 5 повторов
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        List<MatchSpec> matches = scheduler.generateMatches();
        
        // 1 пара ботов × 1 карта × 1 пара фракций × 5 повторов × 2 swap = 10
        assertEquals(10, matches.size());
    }

    /**
     * Тест: большой эксперимент с множеством комбинаций.
     */
    @Test
    void testLargeExperiment() {
        ExperimentSpec spec = createSpec(
                List.of("bot1", "bot2", "bot3", "bot4", "bot5"),  // 5 ботов
                List.of("map1", "map2", "map3"),                   // 3 карты
                List.of("faction1", "faction2"),                   // 2 фракции
                10  // 10 повторов
        );
        
        RoundRobinScheduler scheduler = new RoundRobinScheduler(spec, 12345L);
        
        int expected = scheduler.calculateExpectedMatchCount();
        // 5 ботов -> 10 пар
        // 2 фракции -> 4 пары (2×2)
        // 10 пар × 4 пары фракций × 3 карты × 10 повторов × 2 swap = 2400
        assertEquals(2400, expected);
        
        List<MatchSpec> matches = scheduler.generateMatches();
        assertEquals(expected, matches.size());
        
        // Проверяем уникальность matchId
        Set<String> matchIds = matches.stream()
                .map(MatchSpec::getMatchId)
                .collect(Collectors.toSet());
        assertEquals(matches.size(), matchIds.size());
    }

    // === Вспомогательные методы ===

    private ExperimentSpec createSpec(
            List<String> bots,
            List<String> maps,
            List<String> factions,
            int repeats) {
        return createSpecWithSeedPolicy(bots, maps, factions, repeats, SeedPolicy.DETERMINISTIC);
    }

    private ExperimentSpec createSpecWithSeedPolicy(
            List<String> bots,
            List<String> maps,
            List<String> factions,
            int repeats,
            SeedPolicy seedPolicy) {
        return new ExperimentSpec(
                "test-engine",
                maps,
                "unitset-default",
                factions,
                bots.stream()
                        .map(id -> new com.mycompany.rtsstand.core.BotSpec(
                                id,
                                com.mycompany.rtsstand.core.BotType.BUILTIN,
                                id,
                                null,
                                null))
                        .toList(),
                repeats,
                5000,
                seedPolicy,
                1,
                null
        );
    }
}

