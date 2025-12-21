package com.mycompany.rtsstand.core;

/**
 * Причина окончания матча.
 */
public enum EndReason {
    /** Победа одной стороны */
    VICTORY,
    
    /** Достигнут лимит тиков */
    MAX_TICKS_REACHED,
    
    /** Превышено время на ход */
    TIMEOUT,
    
    /** Ошибка в боте */
    ERROR,
    
    /** Обе стороны уничтожены */
    MUTUAL_DESTRUCTION
}

