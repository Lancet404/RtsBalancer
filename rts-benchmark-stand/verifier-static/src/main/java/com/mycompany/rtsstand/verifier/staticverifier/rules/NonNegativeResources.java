package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Достаточное условие: стартовые ресурсы неотрицательны.
 * <p>
 * Конвенция имен: resource_start_*.
 */
public final class NonNegativeResources implements StaticRule {

    @Override
    public String id() {
        return "resources.nonNegative";
    }

    @Override
    public String description() {
        return "Стартовые ресурсы должны быть >= 0";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) return out;

        for (String key : RuleUtils.sortedKeys(values)) {
            if (!key.startsWith("resource_start_")) continue;
            Double v = values.get(key);
            if (v == null) continue;
            if (v < 0) {
                out.add(new Violation(id(), "Ресурс '%s'=%s < 0".formatted(key, RuleUtils.fmt(v))));
            }
        }
        return out;
    }
}


