package com.mycompany.rtsstand.engine;

import java.util.List;

/**
 * Интерфейс контроллера бота.
 * Реализации управляют ботом в рамках одного матча.
 */
public interface BotController extends AutoCloseable {
    
    /**
     * Инициализация контроллера перед началом матча.
     * 
     * @param context контекст матча
     * @throws Exception если инициализация не удалась
     */
    void init(MatchContext context) throws Exception;
    
    /**
     * Запрос действий на текущий тик.
     * 
     * @param state текущее состояние игры
     * @return список действий (может быть пустым)
     * @throws Exception если обработка не удалась
     */
    List<Action> onTick(GameStateView state) throws Exception;
    
    /**
     * Закрытие контроллера после окончания матча.
     * Вызывается автоматически при использовании try-with-resources.
     */
    @Override
    void close() throws Exception;
}

