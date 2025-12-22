package com.mycompany.rtsstand.dashboard;

/**
 * Одна запись матча из matches.csv.
 */
public record MatchRecord(
        String botA,
        String botB,
        String winner,
        double duration,
        double apmA,
        double apmB
) {
}

