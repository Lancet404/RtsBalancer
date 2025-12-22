package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Проверяет, что значение лежит на сетке: min + k*step (с допуском).
 */
public final class StepAligned implements StaticRule {

    private static final double EPS = 1e-9;

    @Override
    public String id() {
        return "schema.stepAligned";
    }

    @Override
    public String description() {
        return "Значения должны соответствовать шагу параметра (min + k*step)";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (defs == null || values == null) return out;

        for (String key : RuleUtils.sortedKeys(values)) {
            ParameterDef def = defs.get(key);
            if (def == null) continue;
            double step = def.step();
            if (step <= 0) continue;

            Double v = values.get(key);
            if (v == null) continue;

            double k = (v - def.min()) / step;
            if (!RuleUtils.approximatelyInteger(k, EPS)) {
                out.add(new Violation(id(), "Параметр '%s'=%s не соответствует шагу %s от min=%s".formatted(
                        key, RuleUtils.fmt(v), RuleUtils.fmt(step), RuleUtils.fmt(def.min())
                )));
            }
        }

        return out;
    }
}


