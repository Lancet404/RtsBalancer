package com.mycompany.rtsstand.extractor.uppaal;

import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Сборка FormalModelBundle для UPPAAL из шаблонов model.xml / queries.q.
 *
 * Детерминизм:
 * - переменные для шаблона формируются в стабильном порядке (TreeMap по ключам)
 * - artifacts кладём в LinkedHashMap с фиксированным порядком ключей
 */
public final class UppaalBundleBuilder {

    public static final String ARTIFACT_MODEL_XML = "model.xml";
    public static final String ARTIFACT_QUERIES_Q = "queries.q";

    private UppaalBundleBuilder() {
    }

    public static FormalModelBundle build(
            String modelId,
            ParameterSchema schema,
            ParameterVector parameters,
            String modelXmlTemplate,
            String queriesTemplate,
            Map<String, String> extraVars,
            Map<String, String> extraArtifacts
    ) {
        Objects.requireNonNull(schema, "schema");
        Objects.requireNonNull(parameters, "parameters");

        Map<String, String> vars = new TreeMap<>();

        if (extraVars != null) vars.putAll(extraVars);

        // 1) Значения по умолчанию из схемы (стабильный порядок по имени)
        if (schema.parameters() != null) {
            schema.parameters().stream()
                    .filter(Objects::nonNull)
                    .filter(d -> d.name() != null && !d.name().isBlank())
                    .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                    .forEach(d -> vars.put(d.name(), formatNumber(d.defaultValue())));
        }

        if (parameters.values() != null) {
            // Дет. порядок: ключи сортируем
            new TreeMap<>(parameters.values()).forEach((k, v) -> {
                if (k == null || v == null) return;
                vars.put(k, formatNumber(v));
            });
        }

        String modelXml = SimpleUppaalTemplate.render(modelXmlTemplate, vars);
        String queriesQ = SimpleUppaalTemplate.render(queriesTemplate, vars);

        Map<String, String> artifacts = new LinkedHashMap<>();
        artifacts.put(ARTIFACT_MODEL_XML, modelXml);
        artifacts.put(ARTIFACT_QUERIES_Q, queriesQ);
        if (extraArtifacts != null) artifacts.putAll(extraArtifacts);

        return new FormalModelBundle(modelId, schema, Map.copyOf(artifacts));
    }

    private static String formatNumber(Double v) {
        if (v == null) return "";
        if (v.isNaN() || v.isInfinite()) return "0";
        // UPPAAL лучше кормить целыми константами там, где ожидаются int.
        // Здесь просто выводим без экспоненты.
        double r = v;
        if (Math.abs(r - Math.rint(r)) < 1e-9) {
            return Long.toString(Math.round(r));
        }
        return Double.toString(r);
    }
}


