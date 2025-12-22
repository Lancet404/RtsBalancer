package com.mycompany.rtsstand.balance.ir;

import java.util.List;
import java.util.Map;

/**
 * Результат проверки инвариантов/ограничений.
 */
public record VerificationResult(
        boolean ok,
        List<Violation> violations,
        Map<String, Double> metrics
) {
}


