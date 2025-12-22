package com.mycompany.rtsstand.optimizer;

/**
 * Конфигурация NSGA-II.
 */
public record Nsga2Config(
        long seed,
        int populationSize,
        int maxEvaluations,
        boolean latinHypercubeInit,
        boolean enableUppaalVerifier
) {
}


