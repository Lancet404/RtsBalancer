package com.mycompany.rtsstand.verifier.uppaal;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Интеграционный тест verifyta.
 *
 * Важно: тест пропускается, если verifyta недоступен (нет UPPAAL_HOME / -Duppaal.verifyta).
 */
class UppaalVerifierIntegrationTest {

    @Test
    @Timeout(20)
    void verifyta_runsToyModel_passAndFail() throws Exception {
        UppaalVerifierConfig cfg = UppaalVerifierConfig.fromEnvAndProps();
        assumeTrue(cfg.verifytaPath() != null, "verifytaPath не задан");
        assumeTrue(Files.isExecutable(cfg.verifytaPath()), "verifyta не исполняемый: " + cfg.verifytaPath());

        var schema = new ParameterSchema(
                List.of(
                        new ParameterDef("allow_loop", 0.0, 1.0, 1.0, 1.0)
                ),
                Map.of("engine", "toy")
        );

        // Модель: если ALLOW_LOOP==0, то нет переходов => deadlock в init.
        String model = """
                <?xml version="1.0" encoding="utf-8"?>
                <!DOCTYPE nta PUBLIC "-//Uppaal Team//DTD Flat System 1.1//EN" "http://www.it.uu.se/research/group/darts/uppaal/flat-1_2.dtd">
                <nta>
                  <declaration>
                    const int ALLOW_LOOP = ${ALLOW_LOOP};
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
                """;

        String passQueries = """
                // id: no_deadlock
                A[] not deadlock
                """;

        String failQueries = """
                // id: no_deadlock
                A[] not deadlock
                """;

        var verifier = new UppaalVerifier(cfg);

        // PASS: ALLOW_LOOP=1
        FormalModelBundle passBundle = new FormalModelBundle(
                "toy",
                schema,
                Map.of(
                        UppaalVerifier.ARTIFACT_MODEL_XML, model.replace("${ALLOW_LOOP}", "1"),
                        UppaalVerifier.ARTIFACT_QUERIES_Q, passQueries
                )
        );
        var passRes = verifier.verify(passBundle, new EnginePatch("toy", Map.of()));
        assertTrue(passRes.ok(), "Ожидаем PASS, error=" + passRes.error());

        // FAIL: ALLOW_LOOP=0
        FormalModelBundle failBundle = new FormalModelBundle(
                "toy",
                schema,
                Map.of(
                        UppaalVerifier.ARTIFACT_MODEL_XML, model.replace("${ALLOW_LOOP}", "0"),
                        UppaalVerifier.ARTIFACT_QUERIES_Q, failQueries
                )
        );
        var failRes = verifier.verify(failBundle, new EnginePatch("toy", Map.of()));
        assertFalse(failRes.ok(), "Ожидаем FAIL");
        assertTrue(failRes.failedProperties() != null && !failRes.failedProperties().isEmpty(),
                "Ожидаем заполненные failedProperties");
        assertTrue(failRes.failedProperties().get(0).invariantId().contains("no_deadlock"));
    }
}


