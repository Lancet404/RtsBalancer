package com.mycompany.rtsstand.core.util;

import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.BotSpec;
import com.mycompany.rtsstand.core.BotType;
import com.mycompany.rtsstand.core.RunFingerprint;
import com.mycompany.rtsstand.core.SeedPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для FingerprintComputer.
 */
class FingerprintComputerTest {
    private FingerprintComputer computer;

    @BeforeEach
    void setUp() {
        computer = new FingerprintComputer();
    }

    @Test
    void testReproducibility() {
        ExperimentSpec spec = createTestSpec();

        RunFingerprint fp1 = computer.compute(spec);
        RunFingerprint fp2 = computer.compute(spec);

        // configHash должен быть одинаковым для одинаковых спецификаций
        assertEquals(fp1.getConfigHash(), fp2.getConfigHash(),
            "configHash должен быть воспроизводимым");
    }

    @Test
    void testDifferentSpecsProduceDifferentHashes() {
        ExperimentSpec spec1 = createTestSpec();
        ExperimentSpec spec2 = new ExperimentSpec(
            "differentEngine",
            spec1.getMaps(),
            spec1.getUnitSetId(),
            spec1.getFactions(),
            spec1.getBots(),
            spec1.getRepeats(),
            spec1.getMaxTicks(),
            spec1.getSeedPolicy(),
            spec1.getParallelism(),
            spec1.getLogging()
        );

        RunFingerprint fp1 = computer.compute(spec1);
        RunFingerprint fp2 = computer.compute(spec2);

        assertNotEquals(fp1.getConfigHash(), fp2.getConfigHash(),
            "Разные спецификации должны давать разные хеши");
    }

    @Test
    void testMinorChangesAffectHash() {
        ExperimentSpec spec1 = createTestSpec();
        
        // Изменяем только количество повторов
        ExperimentSpec spec2 = new ExperimentSpec(
            spec1.getEngineId(),
            spec1.getMaps(),
            spec1.getUnitSetId(),
            spec1.getFactions(),
            spec1.getBots(),
            spec1.getRepeats() + 1, // Изменение
            spec1.getMaxTicks(),
            spec1.getSeedPolicy(),
            spec1.getParallelism(),
            spec1.getLogging()
        );

        String hash1 = computer.computeConfigHash(spec1);
        String hash2 = computer.computeConfigHash(spec2);

        assertNotEquals(hash1, hash2,
            "Даже минимальное изменение должно изменить хеш");
    }

    @Test
    void testHashFormat() {
        ExperimentSpec spec = createTestSpec();
        String hash = computer.computeConfigHash(spec);

        // SHA-256 должен быть 64 hex символа
        assertEquals(64, hash.length(), "SHA-256 хеш должен быть 64 символа");
        assertTrue(hash.matches("^[a-f0-9]{64}$"),
            "Хеш должен содержать только lowercase hex символы");
    }

    @Test
    void testFingerprintWithGitCommit() {
        ExperimentSpec spec = createTestSpec();

        RunFingerprint fp1 = computer.compute(spec, "commit123", null);
        RunFingerprint fp2 = computer.compute(spec, "commit456", null);

        // configHash должен быть одинаковым
        assertEquals(fp1.getConfigHash(), fp2.getConfigHash());
        
        // Но общий hash должен отличаться из-за разных git commit'ов
        assertNotEquals(fp1.getHash(), fp2.getHash());
        
        assertEquals("commit123", fp1.getGitCommit());
        assertEquals("commit456", fp2.getGitCommit());
    }

    @Test
    void testFingerprintWithEngineVersion() {
        ExperimentSpec spec = createTestSpec();

        RunFingerprint fp1 = computer.compute(spec, null, "v1.0.0");
        RunFingerprint fp2 = computer.compute(spec, null, "v2.0.0");

        // configHash должен быть одинаковым
        assertEquals(fp1.getConfigHash(), fp2.getConfigHash());
        
        // Но общий hash должен отличаться
        assertNotEquals(fp1.getHash(), fp2.getHash());
    }

    @Test
    void testVerify() {
        ExperimentSpec spec = createTestSpec();
        RunFingerprint fingerprint = computer.compute(spec);

        // Проверка должна пройти для той же спецификации
        assertTrue(computer.verify(fingerprint, spec),
            "Верификация должна пройти для идентичной спецификации");
    }

    @Test
    void testVerifyFailsForDifferentSpec() {
        ExperimentSpec spec1 = createTestSpec();
        ExperimentSpec spec2 = new ExperimentSpec(
            "differentEngine",
            spec1.getMaps(),
            spec1.getUnitSetId(),
            spec1.getFactions(),
            spec1.getBots(),
            spec1.getRepeats(),
            spec1.getMaxTicks(),
            spec1.getSeedPolicy(),
            spec1.getParallelism(),
            spec1.getLogging()
        );

        RunFingerprint fingerprint = computer.compute(spec1);

        // Проверка должна провалиться для другой спецификации
        assertFalse(computer.verify(fingerprint, spec2),
            "Верификация должна провалиться для измененной спецификации");
    }

    @Test
    void testOrderIndependence() {
        // Проверяем, что порядок элементов в списках важен
        ExperimentSpec spec1 = new ExperimentSpec(
            "engine",
            List.of("map1", "map2"),
            "units",
            List.of("f1", "f2"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "RandomBiased", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "LightRush", null, null)
            ),
            5, 1000, SeedPolicy.DETERMINISTIC, 1, null
        );

        ExperimentSpec spec2 = new ExperimentSpec(
            "engine",
            List.of("map2", "map1"), // Другой порядок
            "units",
            List.of("f1", "f2"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "RandomBiased", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "LightRush", null, null)
            ),
            5, 1000, SeedPolicy.DETERMINISTIC, 1, null
        );

        String hash1 = computer.computeConfigHash(spec1);
        String hash2 = computer.computeConfigHash(spec2);

        // Порядок элементов должен влиять на хеш
        assertNotEquals(hash1, hash2,
            "Порядок элементов в списках должен влиять на хеш");
    }

    @Test
    void testComplexSpecReproducibility() {
        // Тест с более сложной спецификацией
        ExperimentSpec spec = new ExperimentSpec(
            "microRTS-v2.1",
            List.of("8x8_basesWorkers2", "16x16_mixed", "24x24_obstacle"),
            "standard_v3",
            List.of("terran", "protoss", "zerg"),
            List.of(
                new BotSpec("RandomBot", BotType.BUILTIN, "RandomBiased", null, null),
                new BotSpec("WorkerRush", BotType.BUILTIN, "WorkerRush", null, null),
                new BotSpec("LightRush", BotType.BUILTIN, "LightRush", null, null),
                new BotSpec("HeavyRush", BotType.BUILTIN, "HeavyRush", null, null),
                new BotSpec("RangedRush", BotType.BUILTIN, "RangedRush", null, null)
            ),
            20,
            10000,
            SeedPolicy.DETERMINISTIC,
            8,
            new ExperimentSpec.LoggingConfig(true, true, false)
        );

        // Генерируем fingerprint несколько раз
        String hash1 = computer.computeConfigHash(spec);
        String hash2 = computer.computeConfigHash(spec);
        String hash3 = computer.computeConfigHash(spec);

        assertEquals(hash1, hash2);
        assertEquals(hash2, hash3);
    }

    private ExperimentSpec createTestSpec() {
        return new ExperimentSpec(
            "testEngine",
            List.of("map1", "map2"),
            "standardUnits",
            List.of("faction1", "faction2"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "RandomBiased", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "LightRush", null, null),
                new BotSpec("bot3", BotType.BUILTIN, "WorkerRush", null, null)
            ),
            10,
            5000,
            SeedPolicy.DETERMINISTIC,
            4,
            null
        );
    }
}

