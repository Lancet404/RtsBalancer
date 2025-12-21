package com.mycompany.rtsstand.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Спецификация бота.
 */
public class BotSpec {
    private final String id;
    private final BotType type;
    private final String impl;
    private final Map<String, Object> params;
    private final BotLimits limits;

    @JsonCreator
    public BotSpec(
            @JsonProperty(value = "id", required = true) String id,
            @JsonProperty(value = "type", required = true) BotType type,
            @JsonProperty(value = "impl", required = true) String impl,
            @JsonProperty("params") Map<String, Object> params,
            @JsonProperty("limits") BotLimits limits) {
        this.id = Objects.requireNonNull(id, "id не может быть null");
        this.type = Objects.requireNonNull(type, "type не может быть null");
        this.impl = Objects.requireNonNull(impl, "impl не может быть null");
        this.params = params != null ? Map.copyOf(params) : Collections.emptyMap();
        this.limits = limits != null ? limits : BotLimits.defaultLimits();
        
        validate();
    }

    private void validate() {
        if (id.isBlank()) {
            throw new IllegalArgumentException("id не может быть пустым");
        }
        if (impl.isBlank()) {
            throw new IllegalArgumentException("impl не может быть пустым");
        }
    }

    public String getId() {
        return id;
    }

    public BotType getType() {
        return type;
    }

    public String getImpl() {
        return impl;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public BotLimits getLimits() {
        return limits;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BotSpec botSpec = (BotSpec) o;
        return id.equals(botSpec.id) &&
                type == botSpec.type &&
                impl.equals(botSpec.impl) &&
                params.equals(botSpec.params) &&
                limits.equals(botSpec.limits);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, impl, params, limits);
    }

    @Override
    public String toString() {
        return "BotSpec{id='" + id + "', type=" + type + ", impl='" + impl + "'}";
    }

    /**
     * Лимиты бота.
     */
    public static class BotLimits {
        private final int thinkTimeMs;
        private final Integer apmLimit;

        @JsonCreator
        public BotLimits(
                @JsonProperty("thinkTimeMs") Integer thinkTimeMs,
                @JsonProperty("apmLimit") Integer apmLimit) {
            this.thinkTimeMs = thinkTimeMs != null ? thinkTimeMs : 100;
            this.apmLimit = apmLimit;

            if (this.thinkTimeMs <= 0) {
                throw new IllegalArgumentException("thinkTimeMs должен быть положительным");
            }
            if (this.apmLimit != null && this.apmLimit <= 0) {
                throw new IllegalArgumentException("apmLimit должен быть положительным");
            }
        }

        public static BotLimits defaultLimits() {
            return new BotLimits(100, null);
        }

        public int getThinkTimeMs() {
            return thinkTimeMs;
        }

        public Integer getApmLimit() {
            return apmLimit;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            BotLimits botLimits = (BotLimits) o;
            return thinkTimeMs == botLimits.thinkTimeMs &&
                    Objects.equals(apmLimit, botLimits.apmLimit);
        }

        @Override
        public int hashCode() {
            return Objects.hash(thinkTimeMs, apmLimit);
        }
    }
}

