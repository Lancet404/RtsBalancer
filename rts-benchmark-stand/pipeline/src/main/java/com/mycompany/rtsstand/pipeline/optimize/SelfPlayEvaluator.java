package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

/**
 * Адаптер self-play: оценивает кандидата и возвращает результат с целями и сырыми статистиками.
 */
public interface SelfPlayEvaluator {

    SelfPlayEvalResult evaluate(
            String runId,
            long baseSeed,
            EnginePatch patch,
            ParameterVector parameters,
            OptimizeSpec spec
    );
}


