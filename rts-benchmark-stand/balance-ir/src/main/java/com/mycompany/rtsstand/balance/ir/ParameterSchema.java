package com.mycompany.rtsstand.balance.ir;

import java.util.List;
import java.util.Map;

/**
 * Схема параметров, доступных для оптимизации/балансировки.
 */
public record ParameterSchema(
        List<ParameterDef> parameters,
        Map<String, String> metadata
) {
}


