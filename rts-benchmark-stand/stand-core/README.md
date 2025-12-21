# Stand Core Module

Модуль содержит доменные модели, DTO и утилиты для RTS бенчмаркинга.

## Структура

### Enums

- **BotType** - типы ботов (BUILTIN, COMPETITION, SOCKET)
- **Winner** - победитель матча (A, B, DRAW)
- **EndReason** - причина окончания матча
- **SeedPolicy** - политика генерации seed'ов (FIXED, DETERMINISTIC, RANDOM)

### DTO - Спецификации

#### ExperimentSpec

Полная спецификация эксперимента/бенчмарка.

```java
ExperimentSpec spec = new ExperimentSpec(
    "microRTS",              // engineId
    List.of("map1", "map2"), // maps
    "standard",              // unitSetId
    List.of("f1", "f2"),     // factions
    List.of("b1", "b2"),     // bots
    10,                      // repeats
    5000,                    // maxTicks
    SeedPolicy.DETERMINISTIC,
    4,                       // parallelism
    loggingConfig
);
```

**Валидация:**
- engineId, unitSetId не пустые
- минимум 1 карта
- минимум 1 фракция
- минимум 2 бота (без дубликатов)
- repeats, maxTicks, parallelism > 0

#### BotSpec

Спецификация бота с параметрами и лимитами.

```java
BotSpec bot = new BotSpec(
    "bot-random-1",
    BotType.BUILTIN,
    "RandomBot",
    Map.of("aggression", 0.5),
    new BotSpec.BotLimits(150, 300)
);
```

**BotLimits:**
- `thinkTimeMs` - время на размышление (по умолчанию 100ms)
- `apmLimit` - лимит действий в минуту (optional)

#### FactionSpec

Спецификация фракции с ресурсами и юнитами.

```java
FactionSpec faction = new FactionSpec(
    "humans",
    Map.of("gold", 1000, "wood", 500),
    List.of("townhall", "worker", "worker"),
    Set.of("townhall", "worker", "soldier"),
    Map.of("health", 1.0, "damage", 1.2)
);
```

**Валидация:**
- Ресурсы >= 0
- Множители > 0

#### MatchSpec

Спецификация конкретного матча.

```java
MatchSpec match = new MatchSpec(
    "match-001",
    "map_8x8_1",
    "standard",
    "humans",
    "orcs",
    "bot1",
    "bot2",
    123456789L,
    Map.of("fogOfWar", true)
);
```

### DTO - Результаты

#### MatchResult

Полный результат матча со статистикой.

```java
MatchResult result = new MatchResult(
    "match-001",
    Winner.A,
    2500,
    EndReason.VICTORY,
    new MatchResult.MatchStats(
        500, 100,  // resources A, B
        15, 3,     // unitCount A, B
        10, 2,     // kills A, B
        450, 180   // actions A, B
    ),
    List.of("Error message if any")
);
```

#### RunSummary

Агрегированная статистика запуска.

```java
RunSummary summary = new RunSummary(
    Map.of(
        "bot1", Map.of("bot2", 0.65, "bot3", 0.55),
        "bot2", Map.of("bot1", 0.35, "bot3", 0.48)
    ),
    0.85,     // fairness [0, 1]
    1234.5,   // avgDuration
    Map.of("bot1", 120.5, "bot2", 98.3),  // apmProxy
    Map.of("shannon_entropy", 0.92)       // diversity
);
```

**Валидация:**
- Winrate в диапазоне [0, 1]
- Fairness в диапазоне [0, 1]
- avgDuration >= 0

#### RunFingerprint

Отпечаток для воспроизводимости.

```java
RunFingerprint fingerprint = new RunFingerprint(
    "a".repeat(64),  // SHA-256 hash
    Instant.now(),
    "abc123def456",  // gitCommit (optional)
    "b".repeat(64),  // configHash
    "microRTS-1.0.0" // engineVersion (optional)
);
```

**Валидация:**
- hash и configHash в формате SHA-256 (64 hex символа)

## Утилиты

### DeterministicSeedGenerator

Генератор воспроизводимых seed'ов.

```java
DeterministicSeedGenerator gen = new DeterministicSeedGenerator(12345L);

// Генерация одного seed'а
long seed0 = gen.generate(0);  // Всегда одинаковый для данного baseSeed

// Генерация массива
long[] seeds = gen.generateArray(100);
```

**Особенности:**
- Воспроизводимость: одинаковые baseSeed + index = одинаковый результат
- Отсутствие корреляции между соседними seed'ами
- Использует SHA-256 для хорошего распределения

**Тесты:**
- ✅ Воспроизводимость
- ✅ Уникальность (1000 seed'ов без повторов)
- ✅ Разные baseSeed → разные seed'ы

### FingerprintComputer

Вычисление отпечатков для отслеживания изменений.

```java
FingerprintComputer computer = new FingerprintComputer();

// Вычисление fingerprint
RunFingerprint fp = computer.compute(experimentSpec, "git123", "engine-v1.0");

// Верификация
boolean valid = computer.verify(fp, experimentSpec);
```

**Особенности:**
- Канонический JSON (упорядоченные ключи)
- SHA-256 хеширование
- Учет git commit и версии движка

**Использование:**
1. `configHash` - хеш только от ExperimentSpec
2. `hash` - комбинированный хеш (config + git + engine)
3. `verify()` - проверка соответствия fingerprint спецификации

## Сериализация

Поддержка YAML и JSON через Jackson.

### YAML → DTO

```yaml
engineId: microRTS
maps:
  - map1
  - map2
unitSetId: standard
factions: [faction1, faction2]
bots: [bot1, bot2]
repeats: 10
maxTicks: 5000
seedPolicy: DETERMINISTIC
parallelism: 4
logging:
  verbose: true
  saveReplays: false
```

```java
ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
yamlMapper.registerModule(new JavaTimeModule());

ExperimentSpec spec = yamlMapper.readValue(yaml, ExperimentSpec.class);
```

### DTO → JSON

```java
ObjectMapper jsonMapper = new ObjectMapper();
jsonMapper.registerModule(new JavaTimeModule());

String json = jsonMapper.writeValueAsString(spec);
```

### Round-trip тест

YAML → DTO → JSON → DTO → YAML → DTO

Все представления эквивалентны (проверено в `SerializationTest`).

## Тесты

### SerializationTest (10 тестов)

- ✅ YAML → DTO десериализация
- ✅ DTO → JSON сериализация
- ✅ Round-trip (YAML → JSON → YAML)
- ✅ Валидация всех DTO
- ✅ Ошибки валидации

### DeterministicSeedGeneratorTest (11 тестов)

- ✅ Воспроизводимость
- ✅ Разные baseSeed → разные результаты
- ✅ Разные индексы → разные seed'ы
- ✅ Уникальность 1000 seed'ов
- ✅ Массивы seed'ов
- ✅ Граничные случаи

### FingerprintComputerTest (10 тестов)

- ✅ Воспроизводимость хешей
- ✅ Разные спецификации → разные хеши
- ✅ Минимальные изменения влияют на хеш
- ✅ Формат SHA-256
- ✅ Верификация fingerprints
- ✅ Влияние git/engine version

## Запуск тестов

```bash
# Только stand-core
mvn -s .mvn/settings.xml -pl stand-core clean test

# Результат: 31 тест, все успешно
```

## Зависимости

- Jackson Core (databind)
- Jackson YAML (dataformat-yaml)
- Jackson JSR310 (datatype-jsr310) - для Instant
- SLF4J API
- JUnit Jupiter (test)

## Критерии готовности

✅ **Выполнено:**

1. **DTO:**
   - ExperimentSpec с валидацией
   - MatchSpec, BotSpec, FactionSpec
   - RunFingerprint

2. **Результаты:**
   - MatchResult со статистикой
   - RunSummary с агрегацией

3. **Сериализация:**
   - JSON/YAML через Jackson
   - Валидация полей, диапазонов, уникальности

4. **Утилиты:**
   - DeterministicSeedGenerator с тестами
   - FingerprintComputer с тестами

5. **Тесты:**
   - ✅ YAML → DTO → JSON round-trip
   - ✅ Воспроизводимость seed'ов
   - ✅ Воспроизводимость fingerprints
   - ✅ 31 тест успешно

## Примеры использования

### Создание эксперимента

```java
ExperimentSpec experiment = new ExperimentSpec(
    "microRTS-v2",
    List.of("8x8_base", "16x16_mixed"),
    "standard_units",
    List.of("terran", "protoss"),
    List.of("RandomBot", "WorkerRush", "LightRush"),
    20,
    10000,
    SeedPolicy.DETERMINISTIC,
    8,
    new ExperimentSpec.LoggingConfig(true, false, false)
);
```

### Генерация seed'ов

```java
DeterministicSeedGenerator seedGen = 
    new DeterministicSeedGenerator(42L);

// Для каждого матча
for (int i = 0; i < experiment.getRepeats(); i++) {
    long seed = seedGen.generate(i);
    // Запустить матч с этим seed'ом
}
```

### Вычисление fingerprint

```java
FingerprintComputer computer = new FingerprintComputer();
RunFingerprint fingerprint = computer.compute(
    experiment,
    getGitCommit(),  // optional
    "microRTS-2.1"   // optional
);

// Сохранить fingerprint вместе с результатами
saveResults(results, fingerprint);
```

### Проверка воспроизводимости

```java
// Загрузить старый fingerprint и результаты
RunFingerprint oldFp = loadFingerprint();
ExperimentSpec spec = loadSpec();

// Проверить совпадение
if (!computer.verify(oldFp, spec)) {
    log.warn("Спецификация изменилась!");
}
```

