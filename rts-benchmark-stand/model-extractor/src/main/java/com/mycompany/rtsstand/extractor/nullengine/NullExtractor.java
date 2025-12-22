package com.mycompany.rtsstand.extractor.nullengine;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.extractor.Extractor;
import com.mycompany.rtsstand.extractor.uppaal.UppaalBundleBuilder;

import java.util.List;
import java.util.Map;

/**
 * Extractor для null-engine: используется для smoke-тестов полного пайплайна.
 */
public final class NullExtractor implements Extractor {

    @Override
    public String engineId() {
        return "null-engine";
    }

    @Override
    public ParameterSchema extractSchema() {
        return new ParameterSchema(
                List.of(
                        new ParameterDef("max_cycles", 1.0, 20000.0, 1.0, 1000.0),
                        new ParameterDef("x", 0.0, 1.0, 0.05, 0.5),
                        new ParameterDef("y", 0.0, 1.0, 0.05, 0.5)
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
        // Игрушечная модель UPPAAL с параметром ALLOW_LOOP (через x).
        // Если x < 0.5 -> deadlock (нет переходов), иначе self-loop доступен.
        String modelTemplate = """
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

        String queries = """
                // id: no_deadlock
                A[] not deadlock
                """;

        // ALLOW_LOOP = (x >= 0.5 ? 1 : 0)
        double x = parameters.values() != null ? parameters.values().getOrDefault("x", 0.5) : 0.5;
        int allow = x >= 0.5 ? 1 : 0;

        return UppaalBundleBuilder.build(
                "null-engine-toy-uppaal",
                schema != null ? schema : extractSchema(),
                new ParameterVector(Map.of(
                        "ALLOW_LOOP", (double) allow,
                        "max_cycles", parameters.values().getOrDefault("max_cycles", 1000.0),
                        "x", x,
                        "y", parameters.values().getOrDefault("y", 0.5)
                )),
                modelTemplate,
                queries,
                Map.of("engineId", engineId()),
                Map.of("engineId", engineId())
        );
    }
}


