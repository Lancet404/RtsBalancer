package com.mycompany.rtsstand.extractor.uppaal;

import java.util.Map;

/**
 * Простейший string-template без внешних зависимостей.
 * Поддерживает подстановки вида ${NAME}.
 */
final class SimpleUppaalTemplate {

    private SimpleUppaalTemplate() {
    }

    static String render(String template, Map<String, String> vars) {
        if (template == null) return "";
        if (vars == null || vars.isEmpty()) return template;

        String out = template;
        for (var e : vars.entrySet()) {
            String k = e.getKey();
            String v = e.getValue();
            if (k == null) continue;
            out = out.replace("${" + k + "}", v == null ? "" : v);
        }
        return out;
    }
}


