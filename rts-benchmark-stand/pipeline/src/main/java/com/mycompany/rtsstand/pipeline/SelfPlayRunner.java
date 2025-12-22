package com.mycompany.rtsstand.pipeline;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

/**
 * Заглушечный интерфейс самоигры (self-play), который оценивает параметры в виде ObjectiveVector.
 * <p>
 * В реальной реализации будет запуск матчей, сбор статистики и агрегация метрик.
 */
public interface SelfPlayRunner {

    ObjectiveVector evaluate(ParameterVector parameters);
}


