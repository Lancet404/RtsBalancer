package com.mycompany.rtsstand.balance.ir;

import java.util.Map;

/**
 * Патч, который применим к конкретному движку (engineId) и меняет его параметры.
 * <p>
 * На данном этапе это минимальный контракт (ключ -> значение).
 */
public record EnginePatch(
        String engineId,
        Map<String, Double> scalarUpdates
) {
}


