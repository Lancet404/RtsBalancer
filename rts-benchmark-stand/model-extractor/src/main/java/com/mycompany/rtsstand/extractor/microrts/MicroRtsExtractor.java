package com.mycompany.rtsstand.extractor.microrts;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.extractor.Extractor;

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
}


