package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Кэш результатов оценки кандидатов по sha256(ParameterVector).
 */
public final class EvaluationCache {

    public final ConcurrentHashMap<String, VerificationResult> cacheVerifyStatic = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<String, VerificationResult> cacheVerifyUppaal = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<String, ObjectiveVector> cacheSelfPlay = new ConcurrentHashMap<>();
}


