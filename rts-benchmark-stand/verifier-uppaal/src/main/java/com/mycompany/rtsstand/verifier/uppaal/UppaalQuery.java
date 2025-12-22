package com.mycompany.rtsstand.verifier.uppaal;

/**
 * Описание одного запроса UPPAAL (из queries.q).
 */
public record UppaalQuery(
        String id,
        String formula
) {
}


