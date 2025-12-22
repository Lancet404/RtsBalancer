package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Проверяет, что значения параметров лежат в пределах [min, max] из схемы.
 */
public final class SchemaBoundsRespected implements StaticRule {

    @Override
    public String id() {
        return "schema.bounds";
    }

    @Override
    public String description() {
        return "Все параметры должны лежать в пределах min/max схемы";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (defs == null || values == null) return out;

        for (String key : RuleUtils.sortedKeys(values)) {
            ParameterDef def = defs.get(key);
            if (def == null) continue;
            Double v = values.get(key);
            if (v == null) continue;
            if (v < def.min() || v > def.max()) {
                out.add(new Violation(id(), "Параметр '%s'=%s вне [%s,%s]".formatted(
                        key, RuleUtils.fmt(v), RuleUtils.fmt(def.min()), RuleUtils.fmt(def.max())
                )));
            }
        }

        return out;
    }
}


