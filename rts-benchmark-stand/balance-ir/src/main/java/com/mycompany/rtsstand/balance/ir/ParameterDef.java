package com.mycompany.rtsstand.balance.ir;

/**
 * Описание одного численного параметра баланса.
 */
public record ParameterDef(
        String name,
        double min,
        double max,
        double step,
        double defaultValue
) {
}


