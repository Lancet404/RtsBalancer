package com.mycompany.rtsstand.optimizer;

/**
 * Интерфейс для отслеживания прогресса оптимизации в реальном времени.
 */
public interface OptimizationProgressListener {
    
    /**
     * Вызывается после каждого шага оптимизации.
     * 
     * @param evaluations количество выполненных оценок
     * @param maxEvaluations максимальное количество оценок
     * @param paretoSize текущий размер парето-фронта
     * @param bestFairness лучшее значение fairness
     * @param bestDiversity лучшее значение diversity
     * @param bestApm лучшее значение apm
     * @param bestDuration лучшее значение duration
     */
    void onProgress(
            int evaluations,
            int maxEvaluations,
            int paretoSize,
            double bestFairness,
            double bestDiversity,
            double bestApm,
            double bestDuration
    );
    
    /**
     * Вызывается при завершении оптимизации.
     * 
     * @param finalEvaluations итоговое количество оценок
     * @param finalParetoSize итоговый размер парето-фронта
     */
    void onComplete(int finalEvaluations, int finalParetoSize);
}

