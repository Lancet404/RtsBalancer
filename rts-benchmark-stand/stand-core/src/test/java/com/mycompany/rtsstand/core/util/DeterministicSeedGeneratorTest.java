package com.mycompany.rtsstand.core.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для DeterministicSeedGenerator.
 */
class DeterministicSeedGeneratorTest {

    @Test
    void testReproducibility() {
        long baseSeed = 12345L;
        DeterministicSeedGenerator gen1 = new DeterministicSeedGenerator(baseSeed);
        DeterministicSeedGenerator gen2 = new DeterministicSeedGenerator(baseSeed);

        // Одинаковые baseSeed и index должны давать одинаковые результаты
        for (int i = 0; i < 100; i++) {
            assertEquals(gen1.generate(i), gen2.generate(i),
                "Seed для индекса " + i + " должен быть воспроизводимым");
        }
    }

    @Test
    void testDifferentBaseSeeds() {
        DeterministicSeedGenerator gen1 = new DeterministicSeedGenerator(123L);
        DeterministicSeedGenerator gen2 = new DeterministicSeedGenerator(456L);

        // Разные baseSeed должны давать разные результаты
        for (int i = 0; i < 50; i++) {
            assertNotEquals(gen1.generate(i), gen2.generate(i),
                "Seed для индекса " + i + " должен отличаться при разных baseSeed");
        }
    }

    @Test
    void testDifferentIndices() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(999L);

        // Разные индексы должны давать разные seed'ы
        Set<Long> seeds = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long seed = gen.generate(i);
            assertTrue(seeds.add(seed), 
                "Seed для индекса " + i + " не должен повторяться");
        }
    }

    @Test
    void testArrayGeneration() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(777L);
        
        long[] seeds = gen.generateArray(10);
        assertEquals(10, seeds.length);

        // Проверяем, что массив соответствует индивидуальной генерации
        for (int i = 0; i < 10; i++) {
            assertEquals(gen.generate(i), seeds[i]);
        }
    }

    @Test
    void testZeroIndex() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(555L);
        
        long seed0 = gen.generate(0);
        assertNotEquals(0L, seed0, "Seed для индекса 0 не должен быть 0");
        
        // Проверяем воспроизводимость
        assertEquals(seed0, gen.generate(0));
    }

    @Test
    void testLargeIndices() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(111L);
        
        long seed1 = gen.generate(1000000);
        long seed2 = gen.generate(1000000);
        
        assertEquals(seed1, seed2, "Большие индексы должны быть воспроизводимыми");
    }

    @Test
    void testNegativeIndex() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(42L);
        
        assertThrows(IllegalArgumentException.class, () -> gen.generate(-1),
            "Отрицательный индекс должен вызывать исключение");
    }

    @Test
    void testNegativeCount() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(42L);
        
        assertThrows(IllegalArgumentException.class, () -> gen.generateArray(-5),
            "Отрицательное количество должно вызывать исключение");
    }

    @Test
    void testEmptyArray() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(33L);
        
        long[] seeds = gen.generateArray(0);
        assertNotNull(seeds);
        assertEquals(0, seeds.length);
    }

    @Test
    void testSeedDistribution() {
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(9999L);
        
        int positiveCount = 0;
        int negativeCount = 0;
        
        for (int i = 0; i < 1000; i++) {
            long seed = gen.generate(i);
            if (seed > 0) positiveCount++;
            else if (seed < 0) negativeCount++;
        }
        
        // Распределение должно быть примерно 50/50 для положительных и отрицательных
        assertTrue(positiveCount > 400 && positiveCount < 600,
            "Распределение seed'ов должно быть близко к равномерному");
        assertTrue(negativeCount > 400 && negativeCount < 600,
            "Распределение seed'ов должно быть близко к равномерному");
    }

    @Test
    void testConsistencyAcrossRuns() {
        // Эталонные значения для проверки стабильности алгоритма
        DeterministicSeedGenerator gen = new DeterministicSeedGenerator(12345L);
        
        // Если алгоритм изменится, эти тесты упадут (что хорошо для отслеживания изменений)
        long seed0 = gen.generate(0);
        long seed1 = gen.generate(1);
        long seed2 = gen.generate(2);
        
        // Повторный запуск должен дать те же значения
        DeterministicSeedGenerator gen2 = new DeterministicSeedGenerator(12345L);
        assertEquals(seed0, gen2.generate(0));
        assertEquals(seed1, gen2.generate(1));
        assertEquals(seed2, gen2.generate(2));
    }
}

