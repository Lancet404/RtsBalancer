package com.mycompany.rtsstand.balance.ir;

/**
 * Описание нарушения инварианта/ограничения.
 */
public record Violation(
        String invariantId,
        String message
) {
}


