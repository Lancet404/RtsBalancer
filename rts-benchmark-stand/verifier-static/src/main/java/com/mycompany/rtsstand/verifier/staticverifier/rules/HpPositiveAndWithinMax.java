package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Достаточное условие: HP положительные и (если задан max) HP <= HP_MAX.
 * <p>
 * Конвенции имен: &lt;unit&gt;_hp и &lt;unit&gt;_hp_max.
 */
public final class HpPositiveAndWithinMax implements StaticRule {

    @Override
    public String id() {
        return "hp.positiveWithinMax";
    }

    @Override
    public String description() {
        return "HP должны быть > 0 и не превышать HP_MAX (если он задан)";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null || defs == null) return out;

        for (String prefix : RuleUtils.unitPrefixesForHp(defs)) {
            String hpKey = prefix + "_hp";
            String maxKey = prefix + "_hp_max";

            Optional<Double> hpOpt = RuleUtils.get(values, hpKey);
            if (hpOpt.isEmpty()) continue;
            double hp = hpOpt.get();

            if (hp <= 0) {
                out.add(new Violation(id(), "HP '%s'=%s должен быть > 0".formatted(hpKey, RuleUtils.fmt(hp))));
                continue;
            }

            Optional<Double> maxOpt = RuleUtils.get(values, maxKey);
            if (maxOpt.isPresent()) {
                double max = maxOpt.get();
                if (max <= 0) {
                    out.add(new Violation(id(), "HP_MAX '%s'=%s должен быть > 0".formatted(maxKey, RuleUtils.fmt(max))));
                } else if (hp > max) {
                    out.add(new Violation(id(), "HP '%s'=%s > %s=%s".formatted(
                            hpKey, RuleUtils.fmt(hp), maxKey, RuleUtils.fmt(max)
                    )));
                }
            }
        }

        return out;
    }
}


