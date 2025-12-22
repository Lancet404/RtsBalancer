package com.mycompany.rtsstand.bots.builtin;

import ai.core.AI;
import com.mycompany.rtsstand.core.BotSpec;
import rts.units.UnitTypeTable;

/**
 * Фабрика ботов (стратегий) по BotSpec.impl.
 *
 * Для microRTS возвращает экземпляры {@link AI}.
 */
public interface BotFactory {
    /**
     * Создать AI для заданной спецификации бота.
     *
     * @param botSpec спецификация бота
     * @param utt UnitTypeTable (может быть faction-aware)
     * @return AI
     */
    AI create(BotSpec botSpec, UnitTypeTable utt);
}


