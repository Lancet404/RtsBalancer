package com.mycompany.rtsstand.verifier.uppaal;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Парсер вывода verifyta.
 *
 * Идея: в выводе verifyta в порядке запросов встречаются строки:
 * - "Property is satisfied."
 * - "Property is NOT satisfied."
 *
 * Мы сопоставляем эти результаты с queries.q (по порядку).
 */
final class UppaalVerifytaOutputParser {

    private UppaalVerifytaOutputParser() {
    }

    static ParseResult parse(String stdout, List<UppaalQuery> queries) {
        String out = stdout == null ? "" : stdout;
        String lower = out.toLowerCase(Locale.ROOT);

        List<Boolean> satisfied = new ArrayList<>();

        // Находим маркеры в порядке появления (очень простая эвристика, но работает для типового вывода verifyta).
        // Важно: сначала ищем NOT satisfied, чтобы не поймать "satisfied" внутри.
        int idx = 0;
        while (idx < lower.length()) {
            int notPos = lower.indexOf("property is not satisfied", idx);
            int okPos = lower.indexOf("property is satisfied", idx);

            if (notPos == -1 && okPos == -1) break;

            if (notPos != -1 && (okPos == -1 || notPos < okPos)) {
                satisfied.add(false);
                idx = notPos + "property is not satisfied".length();
            } else {
                satisfied.add(true);
                idx = okPos + "property is satisfied".length();
            }
        }

        // Иногда verifyta пишет "Formula is satisfied." (в старых версиях/режимах) — поддержим и это.
        if (satisfied.isEmpty()) {
            idx = 0;
            while (idx < lower.length()) {
                int notPos = lower.indexOf("formula is not satisfied", idx);
                int okPos = lower.indexOf("formula is satisfied", idx);
                if (notPos == -1 && okPos == -1) break;
                if (notPos != -1 && (okPos == -1 || notPos < okPos)) {
                    satisfied.add(false);
                    idx = notPos + "formula is not satisfied".length();
                } else {
                    satisfied.add(true);
                    idx = okPos + "formula is satisfied".length();
                }
            }
        }

        if (queries == null) queries = List.of();
        if (satisfied.size() != queries.size()) {
            return new ParseResult(false, List.of(), "Не удалось сопоставить результаты verifyta с queries.q: results=%d, queries=%d"
                    .formatted(satisfied.size(), queries.size()));
        }

        List<UppaalQueryFailure> failures = new ArrayList<>();
        for (int i = 0; i < queries.size(); i++) {
            if (!satisfied.get(i)) {
                failures.add(new UppaalQueryFailure(queries.get(i), "verifyta: Property is NOT satisfied"));
            }
        }

        return new ParseResult(true, List.copyOf(failures), null);
    }

    record UppaalQueryFailure(UppaalQuery query, String reason) {
    }

    record ParseResult(boolean ok, List<UppaalQueryFailure> failures, String error) {
    }
}


