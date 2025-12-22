package com.mycompany.rtsstand.bots.builtin;

import ai.RandomBiasedAI;
import ai.core.AI;
import ai.abstraction.LightRush;
import ai.abstraction.WorkerRush;
import ai.abstraction.HeavyDefense;
import ai.abstraction.EconomyRush;
import ai.mcts.naivemcts.NaiveMCTS;
import com.mycompany.rtsstand.core.BotSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rts.units.UnitTypeTable;

import java.util.Map;
import java.util.Objects;

/**
 * Фабрика встроенных стратегий для microRTS.
 *
 * Выбор идет по {@link BotSpec#getImpl()}.
 */
public class BuiltinMicroRtsBotFactory implements BotFactory {
    private static final Logger log = LoggerFactory.getLogger(BuiltinMicroRtsBotFactory.class);

    public static final String IMPL_RANDOM_BIASED = "RandomBiased";
    public static final String IMPL_WORKER_RUSH = "WorkerRush";
    public static final String IMPL_LIGHT_RUSH = "LightRush";
    public static final String IMPL_TURTLE_DEFENSE = "TurtleDefense";
    public static final String IMPL_GREEDY_MACRO = "GreedyMacro";
    public static final String IMPL_SIMPLE_MCTS = "SimpleMCTS";

    @Override
    public AI create(BotSpec botSpec, UnitTypeTable utt) {
        Objects.requireNonNull(botSpec, "botSpec не может быть null");
        Objects.requireNonNull(utt, "utt не может быть null");

        String impl = botSpec.getImpl();

        AI raw = switch (impl) {
            case IMPL_RANDOM_BIASED -> new RandomBiasedAI(utt);
            case IMPL_WORKER_RUSH -> new WorkerRush(utt);
            case IMPL_LIGHT_RUSH -> new LightRush(utt);
            case IMPL_TURTLE_DEFENSE -> new HeavyDefense(utt);
            case IMPL_GREEDY_MACRO -> new EconomyRush(utt);
            case IMPL_SIMPLE_MCTS -> createSimpleMcts(botSpec, utt);
            default -> {
                log.warn("Неизвестный BotSpec.impl='{}' для botId='{}' — fallback на RandomBiased",
                        impl, botSpec.getId());
                yield new RandomBiasedAI(utt);
            }
        };

        Integer windowTicks = readInt(botSpec.getParams(), "apmWindowTicks");
        return new LimitedAi(botSpec.getId(), raw, botSpec.getLimits(), windowTicks);
    }

    private AI createSimpleMcts(BotSpec botSpec, UnitTypeTable utt) {
        int think = botSpec.getLimits().getThinkTimeMs();
        // NaiveMCTS имеет собственный budget по времени; ставим его = thinkTimeMs,
        // а сверху все равно стоит LimitedAi как страховка.
        int availableTime = Math.max(1, think);
        int maxPlayouts = -1;     // ограничиваем временем
        int lookahead = 200;      // умеренный
        int maxDepth = 10;
        float eL = 0.3f, eG = 0.0f, e0 = 0.4f;
        return new NaiveMCTS(availableTime, maxPlayouts, lookahead, maxDepth, eL, eG, e0, new RandomBiasedAI(), new ai.evaluation.SimpleSqrtEvaluationFunction3(), true);
    }

    private Integer readInt(Map<String, Object> params, String key) {
        if (params == null) return null;
        Object v = params.get(key);
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
            return null;
        }
    }
}


