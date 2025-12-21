package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.engine.GameEngine;

/**
 * Провайдер движков игры.
 * 
 * Отвечает за создание и предоставление экземпляров GameEngine по их идентификатору.
 */
public interface EngineProvider {
    /**
     * Получает экземпляр движка по его идентификатору.
     * 
     * @param engineId идентификатор движка
     * @return экземпляр движка
     * @throws IllegalArgumentException если движок с таким ID не поддерживается
     */
    GameEngine getEngine(String engineId);
}

