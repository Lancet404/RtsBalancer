package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.optimizer.Nsga2Config;
import com.mycompany.rtsstand.verifier.uppaal.UppaalVerifier;
import com.mycompany.rtsstand.verifier.uppaal.UppaalVerifierConfig;
import com.mycompany.rtsstand.verifier.staticverifier.StaticVerifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * End-to-end тест: pipeline выполняет static -> uppaal -> selfplay и не вызывает selfplay на FAIL.
 *
 * Тест пропускается, если verifyta недоступен.
 */
class PipelineUppaalGateIntegrationTest {

    @Test
    @Timeout(30)
    void pipeline_discardsUppaalFail_withoutCallingSelfPlay() throws Exception {
        UppaalVerifierConfig cfg = UppaalVerifierConfig.fromEnvAndProps();
        assumeTrue(cfg.verifytaPath() != null, "verifytaPath не задан");
        assumeTrue(Files.isExecutable(cfg.verifytaPath()), "verifyta не исполняемый: " + cfg.verifytaPath());

        var uppaal = new UppaalVerifier(cfg);
        var staticVerifier = new StaticVerifier();

        AtomicInteger selfPlayCalls = new AtomicInteger(0);

        // SelfPlay должен вызываться только если allow_loop==1 (иначе бросаем исключение)
        SelfPlayRunner selfPlay = (p) -> {
            double allow = p.values().getOrDefault("allow_loop", 1.0);
            if (allow < 0.5) {
                throw new IllegalStateException("SelfPlay вызван для кандидата, который должен быть отфильтрован UPPAAL (allow_loop=0)");
            }
            selfPlayCalls.incrementAndGet();
            return new ObjectiveVector(List.of(0.1, 0.9, 5.0, 100.0));
        };

        Path runsDir = Files.createTempDirectory("runs-");

        // 1) Экстрактор с allow_loop=0 => UPPAAL FAIL => selfPlayCalls должен остаться 0
        var failExtractor = new ToyExtractor(0);
        var pipelineFail = new OptimizationPipeline(failExtractor, staticVerifier, uppaal, selfPlay);
        var config = new Nsga2Config(42L, 10, 20, true, true);
        pipelineFail.run(config, runsDir);
        assertEquals(0, selfPlayCalls.get(), "SelfPlay не должен вызываться для UPPAAL-fail кандидатов");

        // 2) Экстрактор с allow_loop=1 => UPPAAL PASS => selfPlay вызывается
        var passExtractor = new ToyExtractor(1);
        var pipelinePass = new OptimizationPipeline(passExtractor, staticVerifier, uppaal, selfPlay);
        pipelinePass.run(config, runsDir);
        assertTrue(selfPlayCalls.get() > 0, "SelfPlay должен вызываться для UPPAAL-pass кандидатов");
    }

    /**
     * Игрушечный Extractor: строит схему, патч, и UPPAAL model.xml/queries.q, зависящие от allow_loop.
     *
     * Если allow_loop==0, система deadlock-ится в initial state => A[] not deadlock FAIL.
     * Если allow_loop==1, self-loop доступен => A[] not deadlock PASS.
     */
    private static final class ToyExtractor implements com.mycompany.rtsstand.extractor.Extractor {
        private final int allowLoopFixed;

        private ToyExtractor(int allowLoopFixed) {
            this.allowLoopFixed = allowLoopFixed;
        }

        @Override
        public String engineId() {
            return "toy-uppaal";
        }

        @Override
        public ParameterSchema extractSchema() {
            // Важно: static verifier требует max_cycles, иначе будет reject до UPPAAL.
            return new ParameterSchema(
                    List.of(
                            new ParameterDef("max_cycles", 1000.0, 1000.0, 1.0, 1000.0),
                            new ParameterDef("allow_loop", allowLoopFixed, allowLoopFixed, 1.0, allowLoopFixed)
                    ),
                    Map.of("engine", engineId())
            );
        }

        @Override
        public EnginePatch apply(ParameterVector parameters) {
            return new EnginePatch(engineId(), parameters.values());
        }

        @Override
        public FormalModelBundle buildFormalModel(ParameterVector parameters, ParameterSchema schema) {
            int allow = allowLoopFixed;

            String model = """
                    <?xml version="1.0" encoding="utf-8"?>
                    <!DOCTYPE nta PUBLIC "-//Uppaal Team//DTD Flat System 1.1//EN" "http://www.it.uu.se/research/group/darts/uppaal/flat-1_2.dtd">
                    <nta>
                      <declaration>
                        const int ALLOW_LOOP = %d;
                      </declaration>
                      <template>
                        <name>P</name>
                        <location id="id0" x="0" y="0"/>
                        <init ref="id0"/>
                        <transition>
                          <source ref="id0"/>
                          <target ref="id0"/>
                          <label kind="guard" x="-10" y="-10">ALLOW_LOOP == 1</label>
                        </transition>
                      </template>
                      <system>
                        P = P();
                        system P;
                      </system>
                    </nta>
                    """.formatted(allow);

            String queries = """
                    // id: no_deadlock
                    A[] not deadlock
                    """;

            return new FormalModelBundle(
                    "toy-model",
                    schema,
                    Map.of(
                            UppaalVerifier.ARTIFACT_MODEL_XML, model,
                            UppaalVerifier.ARTIFACT_QUERIES_Q, queries,
                            "engineId", engineId()
                    )
            );
        }
    }
}


