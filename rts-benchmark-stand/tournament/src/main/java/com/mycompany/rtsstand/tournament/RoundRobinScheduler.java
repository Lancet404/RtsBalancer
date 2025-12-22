package com.mycompany.rtsstand.tournament;

import com.mycompany.rtsstand.core.ExperimentSpec;
import com.mycompany.rtsstand.core.MatchSpec;
import com.mycompany.rtsstand.core.SeedPolicy;
import com.mycompany.rtsstand.core.util.DeterministicSeedGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Генератор MatchSpec из ExperimentSpec.
 * 
 * Создает полное декартово произведение: maps × factionsPairs × botPairs × repeats.
 * Для честности добавляет swap версии каждого матча (A<->B).
 */
public class RoundRobinScheduler {
    private static final Logger log = LoggerFactory.getLogger(RoundRobinScheduler.class);
    
    private final ExperimentSpec spec;
    private final DeterministicSeedGenerator seedGenerator;
    private final Random random;
    
    /**
     * Создает scheduler для заданной спецификации эксперимента.
     * 
     * @param spec спецификация эксперимента
     * @param baseSeed базовый seed для генерации детерминированных seed'ов
     */
    public RoundRobinScheduler(ExperimentSpec spec, long baseSeed) {
        this.spec = Objects.requireNonNull(spec, "spec не может быть null");
        this.seedGenerator = new DeterministicSeedGenerator(baseSeed);
        this.random = new Random(baseSeed);
        
        log.info("Создан RoundRobinScheduler для эксперимента: bots={}, maps={}, factions={}, repeats={}",
                spec.getBots().size(), spec.getMaps().size(), spec.getFactions().size(), spec.getRepeats());
    }
    
    /**
     * Генерирует полный список матчей.
     * 
     * @return список спецификаций матчей
     */
    public List<MatchSpec> generateMatches() {
        List<MatchSpec> matches = new ArrayList<>();
        int matchIndex = 0;
        
        List<String> bots = spec.getBotIds();
        List<String> maps = spec.getMaps();
        List<String> factions = spec.getFactions();
        
        // Генерируем все пары ботов (round-robin)
        List<BotPair> botPairs = generateBotPairs(bots);
        log.debug("Сгенерировано {} пар ботов", botPairs.size());
        
        // Генерируем все пары фракций
        List<FactionPair> factionPairs = generateFactionPairs(factions);
        log.debug("Сгенерировано {} пар фракций", factionPairs.size());
        
        // Декартово произведение: maps × factionPairs × botPairs × repeats × swaps
        for (String mapId : maps) {
            for (FactionPair factionPair : factionPairs) {
                for (BotPair botPair : botPairs) {
                    for (int repeat = 0; repeat < spec.getRepeats(); repeat++) {
                        // Прямой матч
                        MatchSpec directMatch = createMatch(
                                mapId, 
                                factionPair.factionA, 
                                factionPair.factionB,
                                botPair.botA, 
                                botPair.botB, 
                                repeat, 
                                false, 
                                matchIndex++
                        );
                        matches.add(directMatch);
                        
                        // Swap матч (меняем местами ботов для честности)
                        MatchSpec swapMatch = createMatch(
                                mapId, 
                                factionPair.factionB,  // swap фракций
                                factionPair.factionA, 
                                botPair.botB,          // swap ботов
                                botPair.botA, 
                                repeat, 
                                true, 
                                matchIndex++
                        );
                        matches.add(swapMatch);
                    }
                }
            }
        }
        
        log.info("Сгенерировано {} матчей", matches.size());
        return matches;
    }
    
    /**
     * Создает спецификацию матча.
     */
    private MatchSpec createMatch(
            String mapId,
            String factionA,
            String factionB,
            String botA,
            String botB,
            int repeat,
            boolean isSwap,
            int matchIndex) {
        
        // Генерируем детерминированный matchId
        String matchId = generateMatchId(mapId, factionA, factionB, botA, botB, repeat, isSwap);
        
        // Генерируем seed в зависимости от seedPolicy
        long seed = generateSeed(matchIndex);
        
        return new MatchSpec(
                matchId,
                mapId,
                spec.getUnitSetId(),
                factionA,
                factionB,
                botA,
                botB,
                seed,
                Collections.emptyMap()  // rules пока пустые
        );
    }
    
    /**
     * Генерирует детерминированный matchId.
     * 
     * Использует SHA-256 хеш от конкатенации параметров матча.
     * Формат: hash(mapId|factionA|factionB|botA|botB|repeat|swap)
     */
    private String generateMatchId(
            String mapId,
            String factionA,
            String factionB,
            String botA,
            String botB,
            int repeat,
            boolean isSwap) {
        
        // Создаем строку для хеширования
        String data = String.format("%s|%s|%s|%s|%s|%d|%b",
                mapId, factionA, factionB, botA, botB, repeat, isSwap);
        
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            
            // Берем первые 12 байт и конвертируем в hex (24 символа)
            StringBuilder hexString = new StringBuilder();
            for (int i = 0; i < 12; i++) {
                String hex = Integer.toHexString(0xff & hash[i]);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 не доступен", e);
        }
    }
    
    /**
     * Генерирует seed для матча в зависимости от seedPolicy.
     */
    private long generateSeed(int matchIndex) {
        return switch (spec.getSeedPolicy()) {
            case FIXED -> seedGenerator.getBaseSeed();
            case DETERMINISTIC -> seedGenerator.generate(matchIndex);
            case RANDOM -> random.nextLong();
        };
    }
    
    /**
     * Генерирует все пары ботов (каждый с каждым).
     */
    private List<BotPair> generateBotPairs(List<String> bots) {
        List<BotPair> pairs = new ArrayList<>();
        for (int i = 0; i < bots.size(); i++) {
            for (int j = i + 1; j < bots.size(); j++) {
                pairs.add(new BotPair(bots.get(i), bots.get(j)));
            }
        }
        return pairs;
    }
    
    /**
     * Генерирует все пары фракций.
     * 
     * Если фракция одна - создает пару (faction, faction).
     * Если больше - создает все уникальные пары.
     */
    private List<FactionPair> generateFactionPairs(List<String> factions) {
        List<FactionPair> pairs = new ArrayList<>();
        
        if (factions.size() == 1) {
            // Обе стороны играют за одну фракцию
            pairs.add(new FactionPair(factions.get(0), factions.get(0)));
        } else {
            // Генерируем все комбинации (включая одинаковые)
            for (String factionA : factions) {
                for (String factionB : factions) {
                    pairs.add(new FactionPair(factionA, factionB));
                }
            }
        }
        
        return pairs;
    }
    
    /**
     * Вычисляет ожидаемое количество матчей.
     * 
     * Формула: maps × factionPairs × botPairs × repeats × 2 (swap)
     */
    public int calculateExpectedMatchCount() {
        int botCount = spec.getBots().size();
        int botPairs = botCount * (botCount - 1) / 2;
        int factionPairs = spec.getFactions().size() == 1 
                ? 1 
                : spec.getFactions().size() * spec.getFactions().size();
        
        // ×2 потому что для каждого матча есть swap версия
        return spec.getMaps().size() * factionPairs * botPairs * spec.getRepeats() * 2;
    }
    
    /**
     * Пара ботов для матча.
     */
    private record BotPair(String botA, String botB) {}
    
    /**
     * Пара фракций для матча.
     */
    private record FactionPair(String factionA, String factionB) {}
}

