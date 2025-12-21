package com.mycompany.rtsstand.runner;

import com.mycompany.rtsstand.core.MatchResult;

/**
 * Потокобезопасный приёмник результатов матчей.
 * 
 * Используется для сбора результатов в многопоточном окружении.
 * Реализации должны гарантировать потокобезопасность метода onMatchResult.
 */
public interface ResultSink extends AutoCloseable {
    /**
     * Вызывается при завершении матча.
     * 
     * Метод должен быть потокобезопасным и неблокирующим.
     * 
     * @param result результат матча
     */
    void onMatchResult(MatchResult result);
    
    /**
     * Закрывает sink и освобождает ресурсы.
     * 
     * После вызова close() все результаты должны быть обработаны.
     */
    @Override
    void close();
}

