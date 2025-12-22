package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Простые достаточные условия против "бесконечной экономики":
 * - нельзя иметь бесплатные (cost=0) ключевые сущности,
 * - сбор ресурсов не должен быть слишком высоким.
 * <p>
 * Конвенции имен:
 * - *_cost (особенно worker_cost, base_cost, barracks_cost)
 * - resource_gather_rate (ресурсов за тик на рабочего)
 */
public final class NoInfiniteEconomy implements StaticRule {

    private static final double MAX_GATHER_RATE = 5.0;

    @Override
    public String id() {
        return "economy.noInfinite";
    }

    @Override
    public String description() {
        return "Достаточные условия, исключающие тривиальную бесконечную экономику";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) return out;

        // 1) Явно ключевые стоимости не должны быть <= 0
        for (String key : List.of("worker_cost", "base_cost", "barracks_cost")) {
            Optional<Double> vOpt = RuleUtils.get(values, key);
            if (vOpt.isEmpty()) continue;
            double v = vOpt.get();
            if (v <= 0) {
                out.add(new Violation(id(), "Ключевая стоимость '%s'=%s должна быть > 0".formatted(key, RuleUtils.fmt(v))));
            }
        }

        // 2) Сбор ресурсов ограничиваем сверху (очень грубо, но быстро).
        Optional<Double> gatherOpt = RuleUtils.get(values, "resource_gather_rate");
        if (gatherOpt.isPresent()) {
            double g = gatherOpt.get();
            if (g <= 0 || g > MAX_GATHER_RATE) {
                out.add(new Violation(id(), "resource_gather_rate=%s вне (0,%s]".formatted(
                        RuleUtils.fmt(g), RuleUtils.fmt(MAX_GATHER_RATE)
                )));
            }
        }

        return out;
    }
}


