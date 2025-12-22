package com.mycompany.rtsstand.extractor;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

import java.util.Map;

/**
 * Экстрактор контрактов балансировки для конкретного движка.
 */
public interface Extractor {

    /**
     * Идентификатор движка (например, "microrts").
     */
    String engineId();

    /**
     * Строит/возвращает схему параметров, доступных для оптимизации.
     */
    ParameterSchema extractSchema();

    /**
     * Преобразует вектор параметров в патч движка.
     */
    EnginePatch apply(ParameterVector parameters);

    /**
     * Строит детерминированный набор артефактов формальной модели для model checking (например, UPPAAL).
     *
     * Требование детерминизма: одинаковый ParameterVector -> одинаковый FormalModelBundle (включая порядок параметров
     * внутри артефактов).
     *
     * По умолчанию возвращает заглушку без model.xml/queries.q.
     */
    default FormalModelBundle buildFormalModel(ParameterVector parameters, ParameterSchema schema) {
        return new FormalModelBundle(
                "formal-model-stub",
                schema != null ? schema : extractSchema(),
                Map.of("engineId", engineId())
        );
    }
}


