package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.BotSpec;
import com.mycompany.rtsstand.core.BotType;
import com.mycompany.rtsstand.core.SeedPolicy;
import com.mycompany.rtsstand.engine.NullEngine;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для BatchRunner.
 */
class BatchRunnerTest {

    @Test
    void testBatchRunnerCreation() {
        NullEngine engine = new NullEngine();
        BatchRunner runner = new BatchRunner(engine, 4);
        assertNotNull(runner);
    }

    @Test
    void testRunExperiment() {
        NullEngine engine = new NullEngine();
        BatchRunner runner = new BatchRunner(engine, 2);
        
        ExperimentSpec spec = new ExperimentSpec(
            "null-engine",
            List.of("map1"),
            "units",
            List.of("faction1"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "bot1", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "bot2", null, null)
            ),
            2,  // 2 повтора
            100,
            SeedPolicy.DETERMINISTIC,
            2,
            null
        );
        
        BatchRunner.RunResult result = runner.runExperiment(spec);
        
        assertNotNull(result);
        assertNotNull(result.getMatches());
        // 1 карта, 1 пара ботов (bot1 vs bot2), 2 повтора = 2 матча
        assertEquals(2, result.getMatches().size());
    }

    @Test
    void testMultipleBots() {
        NullEngine engine = new NullEngine();
        BatchRunner runner = new BatchRunner(engine, 4);
        
        ExperimentSpec spec = new ExperimentSpec(
            "null-engine",
            List.of("map1"),
            "units",
            List.of("faction1"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "bot1", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "bot2", null, null),
                new BotSpec("bot3", BotType.BUILTIN, "bot3", null, null)
            ),
            1,  // 1 повтор
            100,
            SeedPolicy.DETERMINISTIC,
            4,
            null
        );
        
        BatchRunner.RunResult result = runner.runExperiment(spec);
        
        // 3 бота = 3 пары (1vs2, 1vs3, 2vs3), 1 повтор = 3 матча
        assertEquals(3, result.getMatches().size());
    }
}

