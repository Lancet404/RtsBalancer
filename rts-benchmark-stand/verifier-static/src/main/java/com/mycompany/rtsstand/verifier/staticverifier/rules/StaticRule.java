package com.mycompany.rtsstand.verifier.staticverifier.rules;

import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;
import com.mycompany.rtsstand.balance.ir.Violation;

import java.util.List;
import java.util.Map;

/**
 * Одно правило статической проверки (быстрый пред-фильтр).
 */
public interface StaticRule {

    String id();

    String description();

    /**
     * Возвращает список нарушений (может быть пустым).
     * <p>
     * Важно: порядок результатов должен быть стабильным.
     */
    List<Violation> check(ParameterSchema schema, Map<String, ParameterDef> defs, Map<String, Double> values);
}


