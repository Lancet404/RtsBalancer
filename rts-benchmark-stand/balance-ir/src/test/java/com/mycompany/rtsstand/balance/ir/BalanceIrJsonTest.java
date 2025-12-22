package com.mycompany.rtsstand.balance.ir;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BalanceIrJsonTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();

    @Test
    void roundTrip_parameterSchema() throws Exception {
        var schema = new ParameterSchema(
                List.of(
                        new ParameterDef("worker_hp", 1.0, 10.0, 1.0, 5.0),
                        new ParameterDef("barracks_cost", 1.0, 50.0, 1.0, 20.0)
                ),
                Map.of("engine", "microrts")
        );

        var json = MAPPER.writeValueAsString(schema);
        var restored = MAPPER.readValue(json, ParameterSchema.class);
        assertEquals(schema, restored);
    }

    @Test
    void roundTrip_parameterVector_and_enginePatch() throws Exception {
        var vector = new ParameterVector(Map.of(
                "worker_hp", 6.0,
                "barracks_cost", 18.0
        ));

        var patch = new EnginePatch("microrts", Map.of(
                "worker_hp", 6.0,
                "barracks_cost", 18.0
        ));

        assertEquals(vector, MAPPER.readValue(MAPPER.writeValueAsString(vector), ParameterVector.class));
        assertEquals(patch, MAPPER.readValue(MAPPER.writeValueAsString(patch), EnginePatch.class));
    }

    @Test
    void roundTrip_formalModelBundle_and_verificationResult() throws Exception {
        var schema = new ParameterSchema(
                List.of(new ParameterDef("x", 0.0, 1.0, 0.1, 0.5)),
                Map.of()
        );
        var bundle = new FormalModelBundle(
                "model-1",
                schema,
                Map.of("notes", "минимальная заглушка")
        );

        var result = new VerificationResult(
                false,
                "static",
                List.of(new Violation("inv-1", "x должен быть <= 0.9")),
                Map.of("checked", 1.0),
                null
        );

        assertEquals(bundle, MAPPER.readValue(MAPPER.writeValueAsString(bundle), FormalModelBundle.class));
        assertEquals(result, MAPPER.readValue(MAPPER.writeValueAsString(result), VerificationResult.class));
    }

    @Test
    void roundTrip_objectiveVector_and_paretoEntry() throws Exception {
        var objectives = new ObjectiveVector(List.of(0.75, 123.0));
        var entry = new ParetoEntry(
                new ParameterVector(Map.of("p", 1.0)),
                objectives,
                new VerificationResult(true, "stub", List.of(), Map.of(), null),
                Map.of("seed", "42")
        );

        assertEquals(objectives, MAPPER.readValue(MAPPER.writeValueAsString(objectives), ObjectiveVector.class));
        assertEquals(entry, MAPPER.readValue(MAPPER.writeValueAsString(entry), ParetoEntry.class));
    }
}


