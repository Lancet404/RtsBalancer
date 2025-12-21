package com.mycompany.rtsstand.engine;

import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.MatchSpec;

/**
 * Интерфейс игрового движка.
 */
public interface GameEngine {
    
    /**
     * Возвращает идентификатор движка.
     * 
     * @return ID движка
     */
    String getId();
    
    /**
     * Возвращает версию движка.
     * 
     * @return версия
     */
    String getVersion();
    
    /**
     * Запускает матч согласно спецификации.
     * 
     * @param spec спецификация матча
     * @param botControllerA контроллер бота A
     * @param botControllerB контроллер бота B
     * @return результат матча
     * @throws Exception если запуск не удался
     */
    MatchResult runMatch(
        MatchSpec spec,
        BotController botControllerA,
        BotController botControllerB
    ) throws Exception;
}

