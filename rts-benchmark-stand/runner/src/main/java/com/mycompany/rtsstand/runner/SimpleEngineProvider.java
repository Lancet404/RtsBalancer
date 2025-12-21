package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.engine.GameEngine;
import com.mycompany.rtsstand.engine.NullEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Простая реализация EngineProvider.
 * 
 * Поддерживает:
 * - null-engine: тестовый движок
 * - microrts: microRTS движок (если установлен)
 */
public class SimpleEngineProvider implements EngineProvider {
    private static final Logger log = LoggerFactory.getLogger(SimpleEngineProvider.class);
    
    @Override
    public GameEngine getEngine(String engineId) {
        switch (engineId) {
            case "null-engine":
                return new NullEngine();
                
            case "microrts":
                return createMicroRtsEngine();
                
            default:
                throw new IllegalArgumentException("Неподдерживаемый движок: " + engineId);
        }
    }
    
    /**
     * Создает MicroRtsEngine с помощью рефлексии.
     * 
     * Это позволяет избежать прямой зависимости на engine-microrts.
     */
    private GameEngine createMicroRtsEngine() {
        try {
            Class<?> engineClass = Class.forName(
                    "com.mycompany.rtsstand.engine.microrts.MicroRtsEngine");
            return (GameEngine) engineClass.getDeclaredConstructor().newInstance();
        } catch (ClassNotFoundException e) {
            log.error("MicroRtsEngine не найден. Убедитесь что engine-microrts в classpath");
            throw new IllegalArgumentException("MicroRTS движок недоступен", e);
        } catch (Exception e) {
            log.error("Ошибка создания MicroRtsEngine", e);
            throw new RuntimeException("Не удалось создать MicroRTS движок", e);
        }
    }
}

