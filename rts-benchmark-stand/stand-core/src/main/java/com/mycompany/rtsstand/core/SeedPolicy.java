package com.mycompany.rtsstand.core;

/**
 * Политика генерации seed'ов для матчей.
 */
public enum SeedPolicy {
    /** Фиксированный seed для всех матчей */
    FIXED,
    
    /** Генерация детерминированных seed'ов из базового */
    DETERMINISTIC,
    
    /** Случайные seed'ы */
    RANDOM
}

