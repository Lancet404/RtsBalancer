package com.mycompany.rtsstand.bots;

/**
 * Базовый интерфейс для всех ботов.
 */
public interface Bot {
    
    /**
     * Возвращает имя бота.
     * 
     * @return имя бота
     */
    String getName();
    
    /**
     * Возвращает описание стратегии бота.
     * 
     * @return описание
     */
    String getDescription();
}

