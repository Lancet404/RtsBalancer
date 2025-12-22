package com.mycompany.rtsstand.verifier.uppaal;

import java.util.ArrayList;
import java.util.List;

/**
 * Парсер queries.q.
 *
 * Поддерживаем простой детерминированный формат:
 * - // id: <someId>
 * - <one-line-formula>
 *
 * Пустые строки и комментарии игнорируются.
 * Если id не задан, будет использован q1, q2, ...
 */
final class UppaalQueriesParser {

    private UppaalQueriesParser() {
    }

    static List<UppaalQuery> parse(String queriesQ) {
        if (queriesQ == null) return List.of();

        List<UppaalQuery> out = new ArrayList<>();
        String pendingId = null;

        String[] lines = queriesQ.split("\\R");
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty()) continue;

            if (line.startsWith("//")) {
                String c = line.substring(2).trim();
                if (c.startsWith("id:")) {
                    pendingId = c.substring("id:".length()).trim();
                }
                continue;
            }

            String id = (pendingId != null && !pendingId.isBlank()) ? pendingId : "q" + (out.size() + 1);
            out.add(new UppaalQuery(id, line));
            pendingId = null;
        }

        return List.copyOf(out);
    }
}


