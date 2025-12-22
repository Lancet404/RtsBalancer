package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Достаточное условие: стоимости положительные.
 * <p>
 * Конвенция имен: *_cost.
 */
public final class CostPositive implements StaticRule {

    @Override
    public String id() {
        return "cost.positive";
    }

    @Override
    public String description() {
        return "Cost должен быть > 0";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) return out;

        for (String key : RuleUtils.sortedKeys(values)) {
            if (!key.endsWith("_cost")) continue;
            Double v = values.get(key);
            if (v == null) continue;
            if (v <= 0) {
                out.add(new Violation(id(), "Cost '%s'=%s должен быть > 0".formatted(key, RuleUtils.fmt(v))));
            }
        }
        return out;
    }
}


