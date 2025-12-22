package com.mycompany.rtsstand.balance.ir;

import java.util.Map;

/**
 * Точка на Парето-фронте: параметры -> цели (+ опционально результат верификации/метаданные).
 */
public record ParetoEntry(
        ParameterVector parameters,
        ObjectiveVector objectives,
        VerificationResult verificationResult,
        Map<String, String> metadata
) {
}


