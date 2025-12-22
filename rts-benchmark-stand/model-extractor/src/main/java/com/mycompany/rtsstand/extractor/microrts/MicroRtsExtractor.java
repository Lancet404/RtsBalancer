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
                        // Общие параметры игры
                        new ParameterDef("max_cycles", 1000.0, 20000.0, 100.0, 10000.0),
                        
                        // Worker (рабочий) - основной юнит для сбора ресурсов и строительства
                        new ParameterDef("worker_cost", 1.0, 3.0, 0.1, 1.0),
                        new ParameterDef("worker_hp", 1.0, 5.0, 1.0, 1.0),
                        new ParameterDef("worker_damage", 1.0, 3.0, 1.0, 1.0),
                        new ParameterDef("worker_moveTime", 5.0, 20.0, 1.0, 10.0),
                        new ParameterDef("worker_attackTime", 3.0, 10.0, 1.0, 5.0),
                        new ParameterDef("worker_harvestTime", 10.0, 40.0, 1.0, 20.0),
                        new ParameterDef("worker_produceTime", 30.0, 100.0, 5.0, 50.0),
                        
                        // Base (база) - главное здание
                        new ParameterDef("base_cost", 5.0, 20.0, 1.0, 10.0),
                        new ParameterDef("base_hp", 5.0, 20.0, 1.0, 10.0),
                        new ParameterDef("base_produceTime", 150.0, 350.0, 10.0, 250.0),
                        
                        // Barracks (казармы) - производство военных юнитов
                        new ParameterDef("barracks_cost", 2.0, 10.0, 1.0, 5.0),
                        new ParameterDef("barracks_hp", 2.0, 8.0, 1.0, 4.0),
                        new ParameterDef("barracks_produceTime", 50.0, 250.0, 10.0, 100.0),
                        
                        // Light (легкий юнит) - быстрый, но слабый боец
                        new ParameterDef("light_cost", 1.0, 4.0, 0.5, 2.0),
                        new ParameterDef("light_hp", 2.0, 8.0, 1.0, 4.0),
                        new ParameterDef("light_damage", 1.0, 4.0, 1.0, 2.0),
                        new ParameterDef("light_moveTime", 4.0, 12.0, 1.0, 8.0),
                        new ParameterDef("light_attackTime", 3.0, 8.0, 1.0, 5.0),
                        new ParameterDef("light_produceTime", 50.0, 120.0, 5.0, 80.0),
                        
                        // Heavy (тяжелый юнит) - медленный, но сильный танк
                        new ParameterDef("heavy_cost", 2.0, 5.0, 0.5, 3.0),
                        new ParameterDef("heavy_hp", 4.0, 12.0, 1.0, 8.0),
                        new ParameterDef("heavy_damage", 2.0, 6.0, 1.0, 4.0),
                        new ParameterDef("heavy_moveTime", 8.0, 15.0, 1.0, 10.0),
                        new ParameterDef("heavy_attackTime", 3.0, 8.0, 1.0, 5.0),
                        new ParameterDef("heavy_produceTime", 80.0, 180.0, 10.0, 120.0),
                        
                        // Ranged (дальнобойный юнит) - стреляет издалека
                        new ParameterDef("ranged_cost", 1.5, 4.0, 0.5, 2.0),
                        new ParameterDef("ranged_hp", 1.0, 3.0, 1.0, 1.0),
                        new ParameterDef("ranged_damage", 1.0, 3.0, 1.0, 1.0),
                        new ParameterDef("ranged_attackRange", 3.0, 5.0, 1.0, 3.0),
                        new ParameterDef("ranged_moveTime", 6.0, 15.0, 1.0, 10.0),
                        new ParameterDef("ranged_attackTime", 3.0, 8.0, 1.0, 5.0),
                        new ParameterDef("ranged_produceTime", 60.0, 150.0, 10.0, 100.0)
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


