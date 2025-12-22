package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Достаточные условия конечности матча.
 * <p>
 * Конвенции имен:
 * - max_cycles: верхняя граница тиков/циклов симуляции.
 */
public final class MatchTerminatesBounded implements StaticRule {

    private static final int MAX_ALLOWED_CYCLES = 20000;

    @Override
    public String id() {
        return "match.terminatesBounded";
    }

    @Override
    public String description() {
        return "Должна быть задана конечная верхняя граница длительности матча";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) {
            out.add(new Violation(id(), "Отсутствуют значения параметров (нельзя проверить лимит матча)"));
            return out;
        }

        Optional<Double> cyclesOpt = RuleUtils.get(values, "max_cycles");
        if (cyclesOpt.isEmpty()) {
            out.add(new Violation(id(), "Параметр 'max_cycles' отсутствует"));
            return out;
        }

        double c = cyclesOpt.get();
        if (!RuleUtils.approximatelyInteger(c, 1e-9)) {
            out.add(new Violation(id(), "max_cycles=%s должен быть целым".formatted(RuleUtils.fmt(c))));
            return out;
        }

        int ci = (int) Math.rint(c);
        if (ci <= 0 || ci > MAX_ALLOWED_CYCLES) {
            out.add(new Violation(id(), "max_cycles=%d вне [1,%d]".formatted(ci, MAX_ALLOWED_CYCLES)));
        }

        return out;
    }
}


