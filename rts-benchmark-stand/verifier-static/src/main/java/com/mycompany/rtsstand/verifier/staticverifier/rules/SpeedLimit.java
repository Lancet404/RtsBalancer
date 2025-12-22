package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Достаточное условие: скорости ограничены сверху.
 * <p>
 * Конвенция имен: *_speed.
 */
public final class SpeedLimit implements StaticRule {

    private static final double MAX_SPEED = 10.0;

    @Override
    public String id() {
        return "speed.limit";
    }

    @Override
    public String description() {
        return "Скорости должны быть в разумном диапазоне (0..MAX_SPEED)";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) return out;

        for (String key : RuleUtils.sortedKeys(values)) {
            if (!key.endsWith("_speed")) continue;
            Double v = values.get(key);
            if (v == null) continue;
            if (v <= 0 || v > MAX_SPEED) {
                out.add(new Violation(id(), "Скорость '%s'=%s вне (0,%s]".formatted(
                        key, RuleUtils.fmt(v), RuleUtils.fmt(MAX_SPEED)
                )));
            }
        }
        return out;
    }
}


