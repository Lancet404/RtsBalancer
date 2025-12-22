package com.mycompany.rtsstand.verifier.staticverifier;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticVerifierTest {

    private static ParameterSchema baseSchema() {
        return new ParameterSchema(
                List.of(
                        new ParameterDef("resource_start_gold", 0, 10_000, 1, 200),
                        new ParameterDef("resource_start_wood", 0, 10_000, 1, 200),
                        new ParameterDef("resource_gather_rate", 0.1, 5.0, 0.1, 1.0),

                        new ParameterDef("worker_hp", 1, 50, 1, 5),
                        new ParameterDef("worker_hp_max", 1, 50, 1, 10),
                        new ParameterDef("archer_speed", 0.1, 10.0, 0.1, 1.0),

                        new ParameterDef("barracks_build_time", 1, 200, 1, 30),
                        new ParameterDef("sword_damage", 1, 50, 1, 5),
                        new ParameterDef("worker_cost", 1, 500, 1, 50),
                        new ParameterDef("base_cost", 1, 500, 1, 200),
                        new ParameterDef("barracks_cost", 1, 500, 1, 150),

                        new ParameterDef("map_width", 4, 256, 1, 32),
                        new ParameterDef("map_height", 4, 256, 1, 32),
                        new ParameterDef("spawn_x", 0, 255, 1, 1),
                        new ParameterDef("spawn_y", 0, 255, 1, 1),

                        new ParameterDef("max_cycles", 1, 20000, 1, 4000)
                ),
                Map.of("engine", "microrts")
        );
    }

    @Test
    void valid_defaultConfig_ok() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var result = verifier.verify(new ParameterVector(Map.of()), schema);
        assertTrue(result.ok());
        assertEquals("static", result.backend());
        assertEquals(List.of(), result.failedProperties());
    }

    @Test
    void valid_customConfig_ok() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var params = new ParameterVector(Map.of(
                "worker_hp", 10.0,
                "worker_hp_max", 20.0,
                "archer_speed", 2.0,
                "resource_gather_rate", 1.2,
                "spawn_x", 10.0,
                "spawn_y", 11.0,
                "max_cycles", 10000.0
        ));

        var result = verifier.verify(params, schema);
        assertTrue(result.ok(), () -> result.failedProperties().toString());
        assertEquals("static", result.backend());
    }

    @Test
    void valid_edges_ok() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var params = new ParameterVector(Map.of(
                "resource_start_gold", 0.0,
                "resource_start_wood", 0.0,
                "archer_speed", 10.0,
                "resource_gather_rate", 5.0,
                "max_cycles", 1.0
        ));

        var result = verifier.verify(params, schema);
        assertTrue(result.ok(), () -> result.failedProperties().toString());
    }

    @Test
    void invalid_negativeResource_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var params = new ParameterVector(Map.of(
                "resource_start_gold", -1.0
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(), "resources.nonNegative", "schema.bounds");
    }

    @Test
    void invalid_hpAndStep_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        // hp<=0 ломает HP-инвариант
        var params = new ParameterVector(Map.of(
                "worker_hp", 0.0,
                "worker_hp_max", 10.0,
                "archer_speed", 1.0
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(), "hp.positiveWithinMax");
    }

    @Test
    void invalid_stepAlignment_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        // step=1, min=1 -> 3.3 не на сетке
        var params = new ParameterVector(Map.of(
                "worker_hp", 3.3
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(), "schema.stepAligned");
    }

    @Test
    void invalid_speedOutOfLimitAndBounds_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var params = new ParameterVector(Map.of(
                "archer_speed", 11.0
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(), "speed.limit", "schema.bounds");
    }

    @Test
    void invalid_buildDamageCostEconomy_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        var params = new ParameterVector(Map.of(
                "barracks_build_time", 0.0,
                "sword_damage", 0.0,
                "worker_cost", 0.0,
                "resource_gather_rate", 10.0
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(),
                "buildTime.positive",
                "damage.positive",
                "cost.positive",
                "economy.noInfinite",
                "schema.bounds"
        );
    }

    @Test
    void invalid_spawnAndMatchTermination_fails() {
        var verifier = new StaticVerifier();
        var schema = baseSchema();

        // map_width=32 по умолчанию: spawn_x=100 вне [0,32)
        // max_cycles отсутствует -> правило конечности падает
        var params = new ParameterVector(Map.of(
                "spawn_x", 100.0,
                "spawn_y", 1.0,
                "max_cycles", 0.0
        ));

        var result = verifier.verify(params, schema);
        assertFalse(result.ok());
        assertHasIds(result.failedProperties(),
                "spawn.valid",
                "match.terminatesBounded",
                "schema.bounds"
        );
    }

    private static void assertHasIds(List<?> failed, String... ids) {
        var actual = failed.stream()
                .map(o -> (com.mycompany.rtsstand.balance.ir.Violation) o)
                .map(com.mycompany.rtsstand.balance.ir.Violation::invariantId)
                .collect(Collectors.toSet());
        for (String id : ids) {
            assertTrue(actual.contains(id), "ожидали id=" + id + ", но есть: " + actual);
        }
    }
}


