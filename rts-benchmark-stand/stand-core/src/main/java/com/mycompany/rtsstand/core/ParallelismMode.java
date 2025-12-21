package com.mycompany.rtsstand.core;

/**
 * Режим параллельного выполнения матчей.
 */
public enum ParallelismMode {
    /** Все матчи выполняются в одном JVM процессе с помощью ExecutorService */
    IN_PROCESS,
    
    /** Каждый матч запускается в отдельном Java-процессе (worker) */
    PROCESS
}

