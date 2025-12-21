package com.mycompany.rtsstand.engine;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Абстрактное действие/приказ от бота.
 * Для NullEngine достаточно типа и параметров.
 */
public class Action {
    private final String type;
    private final Map<String, Object> parameters;

    public Action(String type, Map<String, Object> parameters) {
        this.type = Objects.requireNonNull(type, "type не может быть null");
        this.parameters = parameters != null ? 
            Map.copyOf(parameters) : Collections.emptyMap();
    }

    /**
     * Создает простое действие без параметров.
     */
    public static Action simple(String type) {
        return new Action(type, Collections.emptyMap());
    }

    /**
     * Создает действие с параметрами.
     */
    public static Action withParams(String type, Map<String, Object> params) {
        return new Action(type, params);
    }

    public String getType() {
        return type;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Action action = (Action) o;
        return type.equals(action.type) && 
               parameters.equals(action.parameters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, parameters);
    }

    @Override
    public String toString() {
        return "Action{" + type + 
               (parameters.isEmpty() ? "" : ", params=" + parameters) + 
               '}';
    }
}

