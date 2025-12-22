package com.mycompany.rtsstand.balance.ir;

import java.util.Map;

/**
 * Набор артефактов, из которых можно построить/использовать формальную модель
 * для верификации инвариантов.
 */
public record FormalModelBundle(
        String modelId,
        ParameterSchema schema,
        Map<String, String> artifacts
) {
}


