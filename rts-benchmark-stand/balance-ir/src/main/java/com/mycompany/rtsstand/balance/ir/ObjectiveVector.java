package com.mycompany.rtsstand.balance.ir;

import java.util.List;

/**
 * Значения целевых функций (например, win-rate, время матча, стоимость юнитов и т.п.).
 */
public record ObjectiveVector(
        List<Double> values
) {
}


