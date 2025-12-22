package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты сериализации YAML -> DTO -> JSON.
 */
class SerializationTest {
    private ObjectMapper jsonMapper;
    private ObjectMapper yamlMapper;

    @BeforeEach
    void setUp() {
        jsonMapper = new ObjectMapper();
        jsonMapper.registerModule(new JavaTimeModule());
        
        yamlMapper = new ObjectMapper(new YAMLFactory());
        yamlMapper.registerModule(new JavaTimeModule());
    }

    @Test
    void testExperimentSpecYamlToDto() throws Exception {
        String yaml = """
            engineId: microRTS
            maps:
              - map1
              - map2
            unitSetId: standard
            factions:
              - humans
              - orcs
            bots:
              - id: bot1
                type: BUILTIN
                impl: RandomBiased
              - id: bot2
                type: BUILTIN
                impl: LightRush
              - id: bot3
                type: BUILTIN
                impl: WorkerRush
            repeats: 10
            maxTicks: 5000
            seedPolicy: DETERMINISTIC
            parallelism: 4
            logging:
              verbose: true
              saveReplays: false
              saveTraces: true
            """;

        ExperimentSpec spec = yamlMapper.readValue(yaml, ExperimentSpec.class);

        assertNotNull(spec);
        assertEquals("microRTS", spec.getEngineId());
        assertEquals(2, spec.getMaps().size());
        assertEquals("map1", spec.getMaps().get(0));
        assertEquals(3, spec.getBots().size());
        assertEquals(10, spec.getRepeats());
        assertEquals(5000, spec.getMaxTicks());
        assertEquals(SeedPolicy.DETERMINISTIC, spec.getSeedPolicy());
        assertEquals(4, spec.getParallelism());
        assertTrue(spec.getLogging().isVerbose());
        assertTrue(spec.getLogging().isSaveTraces());
        assertFalse(spec.getLogging().isSaveReplays());
    }

    @Test
    void testExperimentSpecDtoToJson() throws Exception {
        ExperimentSpec spec = new ExperimentSpec(
            "testEngine",
            List.of("map1", "map2"),
            "units_v1",
            List.of("faction1", "faction2"),
            List.of(
                new BotSpec("bot1", BotType.BUILTIN, "RandomBiased", null, null),
                new BotSpec("bot2", BotType.BUILTIN, "LightRush", null, null)
            ),
            5,
            3000,
            SeedPolicy.FIXED,
            2,
            null
        );

        String json = jsonMapper.writeValueAsString(spec);
        assertNotNull(json);
        assertTrue(json.contains("\"engineId\":\"testEngine\""));
        assertTrue(json.contains("\"repeats\":5"));
        assertTrue(json.contains("\"maxTicks\":3000"));

        // Обратная десериализация
        ExperimentSpec deserialized = jsonMapper.readValue(json, ExperimentSpec.class);
        assertEquals(spec, deserialized);
    }

    @Test
    void testBotSpecSerialization() throws Exception {
        BotSpec spec = new BotSpec(
            "bot-random-1",
            BotType.BUILTIN,
            "RandomBot",
            Map.of("aggression", 0.5, "exploration", 0.8),
            new BotSpec.BotLimits(150, 300)
        );

        String json = jsonMapper.writeValueAsString(spec);
        BotSpec deserialized = jsonMapper.readValue(json, BotSpec.class);

        assertEquals(spec, deserialized);
        assertEquals("bot-random-1", deserialized.getId());
        assertEquals(BotType.BUILTIN, deserialized.getType());
        assertEquals(150, deserialized.getLimits().getThinkTimeMs());
        assertEquals(300, deserialized.getLimits().getApmLimit());
        assertEquals(0.5, deserialized.getParams().get("aggression"));
    }

    @Test
    void testFactionSpecSerialization() throws Exception {
        // Создаем модификаторы юнитов для теста
        UnitModifier workerMod = new UnitModifier(
            "Worker", 0.8, 1.2, 1.1, 1.3, 1.0, 1.5, 1
        );
        
        FactionSpec spec = new FactionSpec(
            "humans",
            Map.of("gold", 1000, "wood", 500),
            List.of("townhall", "worker", "worker"),
            java.util.Set.of("townhall", "worker", "soldier", "archer"),
            Map.of("health", 1.0, "damage", 1.2),
            null,  // customUnits
            List.of(workerMod)  // unitModifiers
        );

        String json = jsonMapper.writeValueAsString(spec);
        FactionSpec deserialized = jsonMapper.readValue(json, FactionSpec.class);

        assertEquals(spec, deserialized);
        assertEquals(1000, deserialized.getStartResources().get("gold"));
        assertEquals(3, deserialized.getStartingEntities().size());
        assertEquals(4, deserialized.getAllowedEntities().size());
    }

    @Test
    void testMatchSpecSerialization() throws Exception {
        MatchSpec spec = new MatchSpec(
            "match-001",
            "map_8x8_1",
            "standard",
            "humans",
            "orcs",
            "bot1",
            "bot2",
            123456789L,
            Map.of("fogOfWar", true, "timeLimit", 300)
        );

        // JSON serialization
        String json = jsonMapper.writeValueAsString(spec);
        MatchSpec deserialized = jsonMapper.readValue(json, MatchSpec.class);

        assertEquals(spec, deserialized);
        assertEquals(123456789L, deserialized.getSeed());
        assertEquals(true, deserialized.getRules().get("fogOfWar"));
    }

    @Test
    void testMatchResultSerialization() throws Exception {
        MatchResult result = new MatchResult(
            "match-001",
            Winner.A,
            2500,
            EndReason.VICTORY,
            new MatchResult.MatchStats(500, 100, 15, 3, 10, 2, 450, 180),
            List.of("Bot B exceeded think time at tick 1500")
        );

        String json = jsonMapper.writeValueAsString(result);
        MatchResult deserialized = jsonMapper.readValue(json, MatchResult.class);

        assertEquals(result, deserialized);
        assertEquals(Winner.A, deserialized.getWinner());
        assertEquals(2500, deserialized.getTicks());
        assertEquals(450, deserialized.getStats().getActionsA());
        assertEquals(1, deserialized.getErrors().size());
    }

    @Test
    void testRunFingerprintSerialization() throws Exception {
        RunFingerprint fingerprint = new RunFingerprint(
            "a".repeat(64), // SHA-256 hash
            Instant.parse("2024-01-15T10:30:00Z"),
            "abc123def456",
            "b".repeat(64),
            "microRTS-1.0.0"
        );

        String json = jsonMapper.writeValueAsString(fingerprint);
        RunFingerprint deserialized = jsonMapper.readValue(json, RunFingerprint.class);

        assertEquals(fingerprint, deserialized);
        assertEquals("abc123def456", deserialized.getGitCommit());
        assertEquals("microRTS-1.0.0", deserialized.getEngineVersion());
    }

    @Test
    void testRunSummarySerialization() throws Exception {
        RunSummary summary = new RunSummary(
            Map.of(
                "bot1", Map.of("bot2", 0.65, "bot3", 0.55),
                "bot2", Map.of("bot1", 0.35, "bot3", 0.48),
                "bot3", Map.of("bot1", 0.45, "bot2", 0.52)
            ),
            0.85,
            1234.5,
            Map.of("bot1", 120.5, "bot2", 98.3, "bot3", 105.7),
            Map.of("shannon_entropy", 0.92, "gini_coefficient", 0.15)
        );

        String json = jsonMapper.writeValueAsString(summary);
        RunSummary deserialized = jsonMapper.readValue(json, RunSummary.class);

        assertEquals(summary, deserialized);
        assertEquals(0.85, deserialized.getFairness(), 0.001);
        assertEquals(0.65, deserialized.getWinrateMatrix().get("bot1").get("bot2"), 0.001);
    }

    @Test
    void testYamlToJsonRoundTrip() throws Exception {
        // YAML -> DTO
        String yaml = """
            engineId: testEngine
            maps: [map1]
            unitSetId: units
            factions: [f1, f2]
            bots:
              - id: b1
                type: BUILTIN
                impl: RandomBiased
              - id: b2
                type: BUILTIN
                impl: LightRush
            repeats: 3
            maxTicks: 1000
            """;

        ExperimentSpec fromYaml = yamlMapper.readValue(yaml, ExperimentSpec.class);

        // DTO -> JSON
        String json = jsonMapper.writeValueAsString(fromYaml);

        // JSON -> DTO
        ExperimentSpec fromJson = jsonMapper.readValue(json, ExperimentSpec.class);

        // DTO -> YAML
        String yamlAgain = yamlMapper.writeValueAsString(fromJson);
        ExperimentSpec fromYamlAgain = yamlMapper.readValue(yamlAgain, ExperimentSpec.class);

        // Все должны быть равны
        assertEquals(fromYaml, fromJson);
        assertEquals(fromJson, fromYamlAgain);
    }

    @Test
    void testValidationErrors() {
        // Пустой engineId
        assertThrows(IllegalArgumentException.class, () ->
            new ExperimentSpec("", List.of("map1"), "units", 
                             List.of("f1"), List.of(
                                 new BotSpec("b1", BotType.BUILTIN, "RandomBiased", null, null),
                                 new BotSpec("b2", BotType.BUILTIN, "LightRush", null, null)
                             ), 
                             1, 1000, null, null, null)
        );

        // Отрицательный repeats
        assertThrows(IllegalArgumentException.class, () ->
            new ExperimentSpec("engine", List.of("map1"), "units", 
                             List.of("f1"), List.of(
                                 new BotSpec("b1", BotType.BUILTIN, "RandomBiased", null, null),
                                 new BotSpec("b2", BotType.BUILTIN, "LightRush", null, null)
                             ), 
                             -1, 1000, null, null, null)
        );

        // Недостаточно ботов
        assertThrows(IllegalArgumentException.class, () ->
            new ExperimentSpec("engine", List.of("map1"), "units", 
                             List.of("f1"), List.of(
                                 new BotSpec("b1", BotType.BUILTIN, "RandomBiased", null, null)
                             ), 
                             1, 1000, null, null, null)
        );

        // Некорректный hash формат
        assertThrows(IllegalArgumentException.class, () ->
            new RunFingerprint("invalid_hash", Instant.now(), null, 
                             "a".repeat(64), null)
        );

        // Winrate вне диапазона
        assertThrows(IllegalArgumentException.class, () ->
            new RunSummary(
                Map.of("bot1", Map.of("bot2", 1.5)),
                0.5, 100, Map.of(), Map.of()
            )
        );
    }
}

