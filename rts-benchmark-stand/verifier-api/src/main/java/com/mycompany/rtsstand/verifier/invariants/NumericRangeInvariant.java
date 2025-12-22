package com.mycompany.rtsstand.verifier.invariants;

/**
 * Простейший численный инвариант: значение показателя должно лежать в диапазоне.
 */
public record NumericRangeInvariant(
        String id,
        String description,
        String metricKey,
        double minInclusive,
        double maxInclusive
) implements Invariant {
}


