package com.mycompany.rtsstand.bots.builtin;

import ai.RandomBiasedAI;
import ai.core.AI;
import ai.core.ParameterSpecification;
import com.mycompany.rtsstand.core.BotSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rts.GameState;
import rts.PlayerAction;
import rts.UnitAction;
import rts.units.Unit;
import util.Pair;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Обертка над microRTS AI, применяющая лимиты:
 * - thinkTimeMs: если AI думает дольше лимита — fallback к простому policy на этот тик
 * - apmLimit: ограничение количества не-NONE действий (за тик или за окно тиков)
 */
public class LimitedAi extends AI {
    private static final Logger log = LoggerFactory.getLogger(LimitedAi.class);

    private final String botId;
    private final AI delegate;
    private final AI fallback;
    private final int thinkTimeMs;
    private final Integer apmLimit;
    private final int apmWindowTicks;

    private final Deque<Integer> apmWindow = new ArrayDeque<>();
    private int apmWindowSum = 0;

    private final AtomicBoolean loggedThinkTimeOnce = new AtomicBoolean(false);
    private final AtomicBoolean loggedApmOnce = new AtomicBoolean(false);

    public LimitedAi(String botId, AI delegate, BotSpec.BotLimits limits, Integer apmWindowTicks) {
        this.botId = Objects.requireNonNull(botId, "botId не может быть null");
        this.delegate = Objects.requireNonNull(delegate, "delegate не может быть null");
        this.fallback = new RandomBiasedAI(); // простой и быстрый policy

        Objects.requireNonNull(limits, "limits не может быть null");
        this.thinkTimeMs = limits.getThinkTimeMs();
        this.apmLimit = limits.getApmLimit();
        this.apmWindowTicks = apmWindowTicks != null ? Math.max(1, apmWindowTicks) : 1;
    }

    @Override
    public void reset() {
        delegate.reset();
        fallback.reset();
        apmWindow.clear();
        apmWindowSum = 0;
        loggedThinkTimeOnce.set(false);
        loggedApmOnce.set(false);
    }

    @Override
    public AI clone() {
        // clone() в microRTS не обязан копировать internal state.
        return new LimitedAi(botId, delegate.clone(), new BotSpec.BotLimits(thinkTimeMs, apmLimit), apmWindowTicks);
    }

    @Override
    public List<ParameterSpecification> getParameters() {
        return delegate.getParameters();
    }

    @Override
    public PlayerAction getAction(int player, GameState gs) throws Exception {
        long start = System.nanoTime();

        PlayerAction pa;
        try {
            pa = delegate.getAction(player, gs);
        } catch (Exception e) {
            log.debug("bot={} tick={} exception in delegate, fallback used: {}",
                    botId, gs.getTime(), e.toString());
            pa = fallback.getAction(player, gs);
        }

        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        if (elapsedMs > thinkTimeMs) {
            if (loggedThinkTimeOnce.compareAndSet(false, true)) {
                log.info("thinkTimeMs лимит сработал: bot={}, tick={}, limitMs={}, actualMs={} (дальше будет DEBUG)",
                        botId, gs.getTime(), thinkTimeMs, elapsedMs);
            }
            log.debug("thinkTimeMs лимит: bot={}, tick={}, limitMs={}, actualMs={}, fallback",
                    botId, gs.getTime(), thinkTimeMs, elapsedMs);
            pa = fallback.getAction(player, gs);
        }

        if (apmLimit != null) {
            PlayerAction limited = applyApmLimit(pa, gs);
            return limited;
        }

        return pa;
    }

    private PlayerAction applyApmLimit(PlayerAction pa, GameState gs) {
        int nonNone = countNonNone(pa);

        // окно: храним сумму последних N тиков; если окно=1 — по-тиково
        apmWindow.addLast(nonNone);
        apmWindowSum += nonNone;
        while (apmWindow.size() > apmWindowTicks) {
            apmWindowSum -= apmWindow.removeFirst();
        }

        int allowedInWindow = apmLimit;
        if (apmWindowSum <= allowedInWindow) {
            return pa;
        }

        // Нужно “срезать” действия текущего тика
        int over = apmWindowSum - allowedInWindow;
        PlayerAction trimmed = trimNonNone(pa, over);

        int trimmedNonNone = countNonNone(trimmed);
        apmWindowSum -= (nonNone - trimmedNonNone);
        apmWindow.removeLast();
        apmWindow.addLast(trimmedNonNone);

        if (loggedApmOnce.compareAndSet(false, true)) {
            log.info("apmLimit лимит сработал: bot={}, tick={}, windowTicks={}, limitActions={}, dropped={} (дальше будет DEBUG)",
                    botId, gs.getTime(), apmWindowTicks, apmLimit, (nonNone - trimmedNonNone));
        }
        log.debug("apmLimit лимит: bot={}, tick={}, windowTicks={}, limitActions={}, before={}, after={}",
                botId, gs.getTime(), apmWindowTicks, apmLimit, nonNone, trimmedNonNone);

        return trimmed;
    }

    private int countNonNone(PlayerAction pa) {
        int cnt = 0;
        for (Pair<Unit, UnitAction> p : pa.getActions()) {
            if (p.m_b != null && p.m_b.getType() != UnitAction.TYPE_NONE) {
                cnt++;
            }
        }
        return cnt;
    }

    /**
     * Убирает до {@code dropCount} не-NONE действий, заменяя их на NONE (с той же ETA).
     */
    private PlayerAction trimNonNone(PlayerAction pa, int dropCount) {
        if (dropCount <= 0) return pa;

        PlayerAction out = new PlayerAction();

        int dropped = 0;
        for (Pair<Unit, UnitAction> pair : pa.getActions()) {
            Unit u = pair.m_a;
            UnitAction a = pair.m_b;
            if (a != null && a.getType() != UnitAction.TYPE_NONE && dropped < dropCount) {
                out.addUnitAction(u, new UnitAction(UnitAction.TYPE_NONE, a.ETA(u)));
                dropped++;
            } else {
                out.addUnitAction(u, a);
            }
        }

        return out;
    }
}


