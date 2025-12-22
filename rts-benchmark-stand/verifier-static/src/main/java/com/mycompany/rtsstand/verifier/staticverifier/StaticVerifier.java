package com.mycompany.rtsstand.verifier.staticverifier;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.balance.ir.Violation;
import com.mycompany.rtsstand.verifier.Verifier;
import com.mycompany.rtsstand.verifier.staticverifier.rules.BuildTimePositive;
import com.mycompany.rtsstand.verifier.staticverifier.rules.CostPositive;
import com.mycompany.rtsstand.verifier.staticverifier.rules.DamagePositive;
import com.mycompany.rtsstand.verifier.staticverifier.rules.HpPositiveAndWithinMax;
import com.mycompany.rtsstand.verifier.staticverifier.rules.MatchTerminatesBounded;
import com.mycompany.rtsstand.verifier.staticverifier.rules.NoInfiniteEconomy;
import com.mycompany.rtsstand.verifier.staticverifier.rules.NonNegativeResources;
import com.mycompany.rtsstand.verifier.staticverifier.rules.SchemaBoundsRespected;
import com.mycompany.rtsstand.verifier.staticverifier.rules.SpeedLimit;
import com.mycompany.rtsstand.verifier.staticverifier.rules.SpawnValid;
import com.mycompany.rtsstand.verifier.staticverifier.rules.StepAligned;
import com.mycompany.rtsstand.verifier.staticverifier.rules.StaticRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Минимальная заглушка статического верификатора.
 * <p>
 * Быстрый пред-фильтр перед model checking (например, UPPAAL). Не заменяет model checking.
 */
public final class StaticVerifier implements Verifier {

    @Override
    public VerificationResult verify(FormalModelBundle model, EnginePatch patch) {
        ParameterSchema schema = model != null ? model.schema() : null;
        ParameterVector vector = patch != null && patch.scalarUpdates() != null
                ? new ParameterVector(patch.scalarUpdates())
                : new ParameterVector(Map.of());

        return verify(vector, schema);
    }

    /**
     * Основной API: принимает параметры и схему и возвращает результат статической проверки.
     */
    public VerificationResult verify(ParameterVector parameters, ParameterSchema schema) {
        Objects.requireNonNull(parameters, "parameters");
        Objects.requireNonNull(schema, "schema");

        Map<String, ParameterDef> defs = schema.parameters() == null
                ? Map.of()
                : schema.parameters().stream()
                .filter(Objects::nonNull)
                .filter(d -> d.name() != null && !d.name().isBlank())
                .collect(Collectors.toMap(ParameterDef::name, d -> d, (a, b) -> a, LinkedHashMap::new));

        Map<String, Double> resolved = resolveWithDefaults(defs, parameters);

        List<StaticRule> rules = List.of(
                new SchemaBoundsRespected(),
                new StepAligned(),
                new NonNegativeResources(),
                new HpPositiveAndWithinMax(),
                new SpeedLimit(),
                new BuildTimePositive(),
                new DamagePositive(),
                new CostPositive(),
                new SpawnValid(),
                new NoInfiniteEconomy(),
                new MatchTerminatesBounded()
        );

        List<Violation> failed = new ArrayList<>();
        for (StaticRule rule : rules) {
            failed.addAll(rule.check(schema, defs, resolved));
        }

        var ok = failed.isEmpty();
        var metrics = new HashMap<String, Double>();
        metrics.put("checkedRules", (double) rules.size());
        metrics.put("failedProperties", (double) failed.size());

        return new VerificationResult(ok, "static", List.copyOf(failed), metrics, null);
    }

    private static Map<String, Double> resolveWithDefaults(Map<String, ParameterDef> defs, ParameterVector parameters) {
        Map<String, Double> resolved = new LinkedHashMap<>();

        defs.values().forEach(def -> resolved.put(def.name(), def.defaultValue()));

        if (parameters.values() != null) {
            parameters.values().forEach((k, v) -> {
                if (k == null) return;
                if (!defs.containsKey(k)) return;
                if (v == null) return;
                if (Double.isNaN(v) || Double.isInfinite(v)) return;
                resolved.put(k, v);
            });
        }

        return resolved;
    }
}


