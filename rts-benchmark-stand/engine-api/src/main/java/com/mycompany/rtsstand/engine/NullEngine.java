package com.mycompany.rtsstand.engine;

import com.mycompany.rtsstand.core.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Тестовая реализация движка без реальной симуляции.
 * 
 * Симулирует матч за N тиков, победитель определяется детерминированно от seed.
 * Полезно для тестирования турнирной системы и runner'а без накладных расходов на реальную игру.
 */
public class NullEngine implements GameEngine {
    private static final Logger log = LoggerFactory.getLogger(NullEngine.class);
    
    private final int defaultTicks;
    private final boolean callBots;

    /**
     * Создает NullEngine с параметрами по умолчанию.
     */
    public NullEngine() {
        this(100, false);
    }

    /**
     * Создает NullEngine с заданными параметрами.
     * 
     * @param defaultTicks количество тиков по умолчанию
     * @param callBots вызывать ли методы ботов (для тестирования интеграции)
     */
    public NullEngine(int defaultTicks, boolean callBots) {
        this.defaultTicks = defaultTicks;
        this.callBots = callBots;
    }

    @Override
    public String getId() {
        return "null-engine";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public MatchResult runMatch(
            MatchSpec spec,
            BotController botControllerA,
            BotController botControllerB) throws Exception {
        
        log.debug("Запуск null-матча: {}", spec.getMatchId());
        
        // Создаем контекст
        MatchContext context = new MatchContext(
            spec.getMapId(),
            spec.getUnitSetId(),
            spec.getFactionA(),
            spec.getFactionB(),
            spec.getRules(),
            spec.getSeed()
        );

        // Определяем длительность матча из правил или используем дефолт
        int maxTicks = spec.getRules().containsKey("maxTicks") ?
            ((Number) spec.getRules().get("maxTicks")).intValue() : defaultTicks;

        // Инициализируем ботов если нужно
        if (callBots) {
            botControllerA.init(context);
            botControllerB.init(context);
        }

        // Детерминированный RNG от seed
        Random rng = new Random(spec.getSeed());
        
        // Симулируем тики
        int actualTicks = simulateTicks(
            rng, maxTicks, botControllerA, botControllerB
        );

        // Закрываем ботов если нужно
        if (callBots) {
            botControllerA.close();
            botControllerB.close();
        }

        // Детерминированно определяем победителя от seed
        Winner winner = determineWinner(rng);
        
        // Генерируем детерминированную статистику
        MatchResult.MatchStats stats = generateStats(rng, winner);

        return new MatchResult(
            spec.getMatchId(),
            winner,
            actualTicks,
            actualTicks >= maxTicks ? EndReason.MAX_TICKS_REACHED : EndReason.VICTORY,
            stats,
            null
        );
    }

    /**
     * Симулирует тики матча.
     */
    private int simulateTicks(
            Random rng,
            int maxTicks,
            BotController botA,
            BotController botB) throws Exception {
        
        if (!callBots) {
            // Быстрый путь: просто возвращаем случайное количество тиков
            // nextInt(origin, bound) - bound является exclusive, поэтому не +1
            int minTicks = Math.max(1, maxTicks / 2);
            return minTicks + rng.nextInt(maxTicks - minTicks + 1);
        }

        // Медленный путь: реально вызываем ботов
        for (int tick = 0; tick < maxTicks; tick++) {
            GameStateView state = createDummyState(tick, rng);
            
            // Вызываем ботов
            botA.onTick(state);
            botB.onTick(state);
            
            // Случайно заканчиваем раньше
            if (tick > maxTicks / 2 && rng.nextDouble() < 0.01) {
                return tick;
            }
        }
        
        return maxTicks;
    }

    /**
     * Создает фиктивное состояние игры.
     */
    private GameStateView createDummyState(int tick, Random rng) {
        Map<String, Integer> resources = Map.of("gold", rng.nextInt(1000));
        GameStateView.UnitsSummary units = new GameStateView.UnitsSummary(
            rng.nextInt(20),
            Map.of("worker", rng.nextInt(10))
        );
        
        return new GameStateView(tick, resources, resources, units, units);
    }

    /**
     * Детерминированно определяет победителя.
     */
    private Winner determineWinner(Random rng) {
        double chance = rng.nextDouble();
        if (chance < 0.45) {
            return Winner.A;
        } else if (chance < 0.90) {
            return Winner.B;
        } else {
            return Winner.DRAW;
        }
    }

    /**
     * Генерирует детерминированную статистику.
     */
    private MatchResult.MatchStats generateStats(Random rng, Winner winner) {
        // Победитель получает больше ресурсов и юнитов
        boolean aWins = winner == Winner.A;
        
        int resourcesA = rng.nextInt(500, 1500);
        int resourcesB = aWins ? 
            rng.nextInt(100, resourcesA) : 
            rng.nextInt(resourcesA, 2000);
        
        int unitsA = rng.nextInt(5, 20);
        int unitsB = aWins ? 
            rng.nextInt(1, unitsA) : 
            rng.nextInt(unitsA, 25);
        
        int killsA = rng.nextInt(0, 15);
        int killsB = rng.nextInt(0, 15);
        
        int actionsA = rng.nextInt(50, 500);
        int actionsB = rng.nextInt(50, 500);

        return new MatchResult.MatchStats(
            resourcesA, resourcesB,
            unitsA, unitsB,
            killsA, killsB,
            actionsA, actionsB
        );
    }
}

