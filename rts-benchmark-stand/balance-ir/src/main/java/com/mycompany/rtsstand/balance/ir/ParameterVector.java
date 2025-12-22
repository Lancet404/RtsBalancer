package com.mycompany.rtsstand.balance.ir;

import java.util.Map;

/**
 * Конкретный вектор параметров (значения по именам параметров).
 */
public record ParameterVector(
        Map<String, Double> values
) {
}


