package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

/**
 * Вычисляет значения целевых функций для конкретного вектора параметров.
 */
public interface ObjectiveEvaluator {

    ObjectiveVector evaluate(ParameterVector parameters);
}


