package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Достаточное условие: координаты спауна валидны и лежат в пределах карты.
 * <p>
 * Конвенции имен: spawn_x, spawn_y и (map_width, map_height) либо metadata (mapWidth/mapHeight).
 */
public final class SpawnValid implements StaticRule {

    @Override
    public String id() {
        return "spawn.valid";
    }

    @Override
    public String description() {
        return "Spawn координаты должны быть целыми и в пределах карты";
    }

    @Override
    public List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values) {
        List<Violation> out = new ArrayList<>();
        if (values == null) return out;

        Optional<Double> sxOpt = RuleUtils.get(values, "spawn_x");
        Optional<Double> syOpt = RuleUtils.get(values, "spawn_y");
        if (sxOpt.isEmpty() && syOpt.isEmpty()) return out; // правило применимо только если параметры присутствуют

        Optional<Double> wOpt = RuleUtils.get(values, "map_width").or(() -> parseMeta(schema, "mapWidth"));
        Optional<Double> hOpt = RuleUtils.get(values, "map_height").or(() -> parseMeta(schema, "mapHeight"));

        int w = wOpt.map(Double::intValue).orElse(128);
        int h = hOpt.map(Double::intValue).orElse(128);

        if (sxOpt.isPresent()) {
            double sx = sxOpt.get();
            if (!RuleUtils.approximatelyInteger(sx, 1e-9)) {
                out.add(new Violation(id(), "spawn_x=%s должен быть целым".formatted(RuleUtils.fmt(sx))));
            } else if (sx < 0 || sx >= w) {
                out.add(new Violation(id(), "spawn_x=%s вне [0,%d)".formatted(RuleUtils.fmt(sx), w)));
            }
        }

        if (syOpt.isPresent()) {
            double sy = syOpt.get();
            if (!RuleUtils.approximatelyInteger(sy, 1e-9)) {
                out.add(new Violation(id(), "spawn_y=%s должен быть целым".formatted(RuleUtils.fmt(sy))));
            } else if (sy < 0 || sy >= h) {
                out.add(new Violation(id(), "spawn_y=%s вне [0,%d)".formatted(RuleUtils.fmt(sy), h)));
            }
        }

        return out;
    }

    private static Optional<Double> parseMeta(ParameterSchema schema, String key) {
        if (schema == null || schema.metadata() == null) return Optional.empty();
        String raw = schema.metadata().get(key);
        if (raw == null) return Optional.empty();
        try {
            return Optional.of(Double.parseDouble(raw));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}


