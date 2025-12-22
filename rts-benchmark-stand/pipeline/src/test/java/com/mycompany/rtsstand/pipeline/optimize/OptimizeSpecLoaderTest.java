package com.mycompany.rtsstand.pipeline.optimize;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptimizeSpecLoaderTest {

    @Test
    void load_validatesRequiredFields() throws Exception {
        String yaml = """
                run:
                  outDir: runs
                  baseSeed: 1
                engine:
                  engineId: null-engine
                assets:
                  maps: [map-8x8]
                  unitSetId: standard-units
                  factions: [faction-a]
                bots:
                  portfolio:
                    - id: a
                      type: BUILTIN
                      impl: RandomBiased
                    - id: b
                      type: BUILTIN
                      impl: LightRush
                selfplay:
                  repeatsPerPair: 1
                  maxTicks: 100
                  scheduler:
                    type: round-robin
                    swapSides: true
                  parallelism:
                    mode: IN_PROCESS
                    workers: 1
                verifier:
                  enableStatic: true
                  enableUppaal: false
                  uppaal:
                    timeoutMs: 1000
                optimizer:
                  algorithm: NSGA2
                  budget:
                    evaluations: 10
                    populationSize: 5
                  initialization:
                    latinHypercubeInit: true
                  objectives:
                    minimize: [fairness, apmProxy, avgDuration]
                    maximize: [diversity]
                  constraints:
                    discardInfeasible: true
                  caching:
                    enabled: true
                    dir: runs/${runId}/cache
                dashboard:
                  enabled: true
                """;

        Path tmp = Files.createTempFile("optimize-", ".yaml");
        Files.writeString(tmp, yaml);
        OptimizeSpec spec = OptimizeSpecLoader.load(tmp);
        assertTrue(spec.optimizer.caching.enabled);
    }

    @Test
    void load_throwsOnMissingBots() throws Exception {
        String yaml = """
                run:
                  outDir: runs
                  baseSeed: 1
                engine:
                  engineId: null-engine
                assets:
                  maps: [map-8x8]
                  unitSetId: standard-units
                  factions: [faction-a]
                bots:
                  portfolio: []
                selfplay:
                  repeatsPerPair: 1
                  maxTicks: 100
                  scheduler:
                    type: round-robin
                    swapSides: true
                  parallelism:
                    mode: IN_PROCESS
                    workers: 1
                verifier:
                  enableStatic: true
                  enableUppaal: false
                  uppaal:
                    timeoutMs: 1000
                optimizer:
                  algorithm: NSGA2
                  budget:
                    evaluations: 10
                    populationSize: 5
                  initialization:
                    latinHypercubeInit: true
                  objectives:
                    minimize: [fairness, apmProxy, avgDuration]
                    maximize: [diversity]
                  constraints:
                    discardInfeasible: true
                  caching:
                    enabled: true
                    dir: runs/${runId}/cache
                dashboard:
                  enabled: true
                """;

        Path tmp = Files.createTempFile("optimize-", ".yaml");
        Files.writeString(tmp, yaml);
        assertThrows(IllegalArgumentException.class, () -> OptimizeSpecLoader.load(tmp));
    }
}


