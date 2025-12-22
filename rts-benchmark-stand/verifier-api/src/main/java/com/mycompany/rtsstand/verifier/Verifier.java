package com.mycompany.rtsstand.verifier;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.VerificationResult;

/**
 * Верификатор инвариантов/ограничений для формальной модели.
 */
public interface Verifier {

    /**
     * Проверяет модель с применённым патчем параметров.
     */
    VerificationResult verify(FormalModelBundle model, EnginePatch patch);
}


