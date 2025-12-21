package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.Winner;

/**
 * Вычисляет базовые метрики из MatchResult.
 */
public class MatchMetricsComputer {
    
    /**
     * Извлекает длительность матча в тиках.
     */
    public int getDuration(MatchResult result) {
        return result.getTicks();
    }
    
    /**
     * Вычисляет APM (Actions Per Minute) proxy для стороны A.
     * 
     * Формула: (actionsA / ticks) * 1000
     * 
     * @return APM proxy на 1000 тиков, или 0 если ticks = 0
     */
    public double getApmProxyA(MatchResult result) {
        if (result.getTicks() == 0) {
            return 0.0;
        }
        return (double) result.getStats().getActionsA() / result.getTicks() * 1000;
    }
    
    /**
     * Вычисляет APM proxy для стороны B.
     */
    public double getApmProxyB(MatchResult result) {
        if (result.getTicks() == 0) {
            return 0.0;
        }
        return (double) result.getStats().getActionsB() / result.getTicks() * 1000;
    }
    
    /**
     * Проверяет, выиграла ли сторона A.
     */
    public boolean isWinnerA(MatchResult result) {
        return result.getWinner() == Winner.A;
    }
    
    /**
     * Проверяет, выиграла ли сторона B.
     */
    public boolean isWinnerB(MatchResult result) {
        return result.getWinner() == Winner.B;
    }
    
    /**
     * Проверяет, закончился ли матч ничьей.
     */
    public boolean isDraw(MatchResult result) {
        return result.getWinner() == Winner.DRAW;
    }
    
    /**
     * Возвращает количество ошибок в матче.
     */
    public int getErrorCount(MatchResult result) {
        return result.getErrors().size();
    }
    
    /**
     * Проверяет, имел ли матч ошибки.
     */
    public boolean hasErrors(MatchResult result) {
        return !result.getErrors().isEmpty();
    }
}

