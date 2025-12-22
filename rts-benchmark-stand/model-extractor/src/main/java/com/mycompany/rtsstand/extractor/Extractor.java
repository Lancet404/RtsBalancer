package com.mycompany.rtsstand.extractor;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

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
}


