package com.mycompany.rtsstand.extractor.microrts;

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
 * Минимальная заглушечная реализация Extractor для microRTS.
 * <p>
 * На следующем шаге можно привязать реальные параметры/файлы движка.
 */
public final class MicroRtsExtractor implements Extractor {

    @Override
    public String engineId() {
        return "microrts";
    }

    @Override
    public ParameterSchema extractSchema() {
        return new ParameterSchema(
                List.of(
                        new ParameterDef("worker_hp", 1.0, 10.0, 1.0, 5.0),
                        new ParameterDef("barracks_cost", 1.0, 50.0, 1.0, 20.0)
                ),
                Map.of("engine", engineId())
        );
    }

    @Override
    public EnginePatch apply(ParameterVector parameters) {
        // Заглушка: принимаем любые ключи из вектора параметров как "скалярные обновления".
        return new EnginePatch(engineId(), parameters.values());
    }

    @Override
    public FormalModelBundle buildFormalModel(ParameterVector parameters, ParameterSchema schema) {
        // Пока игрушечная модель UPPAAL (заглушка для архитектуры): используем параметры как константы.
        // Это позволит подключить verifyta и end-to-end тесты.

        String modelXmlTemplate = """
                <?xml version="1.0" encoding="utf-8"?>
                <!DOCTYPE nta PUBLIC "-//Uppaal Team//DTD Flat System 1.1//EN" "http://www.it.uu.se/research/group/darts/uppaal/flat-1_2.dtd">
                <nta>
                  <declaration>
                    // Константы из параметров (детерминированная подстановка)
                    const int worker_hp = ${worker_hp};
                    const int barracks_cost = ${barracks_cost};
                    clock x;
                  </declaration>
                  <template>
                    <name>Loop</name>
                    <location id="id0" x="0" y="0"/>
                    <init ref="id0"/>
                    <transition>
                      <source ref="id0"/>
                      <target ref="id0"/>
                    </transition>
                  </template>
                  <system>
                    Loop = Loop();
                    system Loop;
                  </system>
                </nta>
                """;

        String queriesTemplate = """
                // id: no_deadlock
                A[] not deadlock
                """;

        return UppaalBundleBuilder.build(
                "microrts-uppaal-stub",
                schema != null ? schema : extractSchema(),
                parameters,
                modelXmlTemplate,
                queriesTemplate,
                Map.of("engineId", engineId()),
                Map.of("engineId", engineId())
        );
    }
}


