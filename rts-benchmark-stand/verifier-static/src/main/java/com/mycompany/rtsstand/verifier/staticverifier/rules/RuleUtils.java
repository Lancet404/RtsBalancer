package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

final class RuleUtils {

    private RuleUtils() {
    }

    static SortedSet<String> sortedKeys(Map<String, Double> values) {
        TreeSet<String> keys = new TreeSet<>(Comparator.naturalOrder());
        if (values == null) return keys;
        keys.addAll(values.keySet());
        return keys;
    }

    static boolean hasKey(Map<String, Double> values, String key) {
        return values != null && values.containsKey(key);
    }

    static Optional<Double> get(Map<String, Double> values, String key) {
        if (values == null) return Optional.empty();
        Double v = values.get(key);
        return Optional.ofNullable(v);
    }

    static Optional<Double> getDefMax(Map<String, ParameterDef> defs, String key) {
        if (defs == null) return Optional.empty();
        ParameterDef def = defs.get(key);
        return def == null ? Optional.empty() : Optional.of(def.max());
    }

    static Optional<Double> getDefMin(Map<String, ParameterDef> defs, String key) {
        if (defs == null) return Optional.empty();
        ParameterDef def = defs.get(key);
        return def == null ? Optional.empty() : Optional.of(def.min());
    }

    static Optional<Double> getDefStep(Map<String, ParameterDef> defs, String key) {
        if (defs == null) return Optional.empty();
        ParameterDef def = defs.get(key);
        return def == null ? Optional.empty() : Optional.of(def.step());
    }

    static Optional<Double> getDefDefault(Map<String, ParameterDef> defs, String key) {
        if (defs == null) return Optional.empty();
        ParameterDef def = defs.get(key);
        return def == null ? Optional.empty() : Optional.of(def.defaultValue());
    }

    static boolean approximatelyInteger(double x, double eps) {
        return Math.abs(x - Math.rint(x)) <= eps;
    }

    static String fmt(double v) {
        // Стабильное форматирование чисел для сообщений (точка как разделитель).
        return String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    static List<String> unitPrefixesForHp(Map<String, ParameterDef> defs) {
        List<String> prefixes = new ArrayList<>();
        if (defs == null) return prefixes;
        for (String key : new TreeSet<>(defs.keySet())) {
            if (key.endsWith("_hp")) {
                prefixes.add(key.substring(0, key.length() - "_hp".length()));
            }
        }
        return prefixes;
    }
}


