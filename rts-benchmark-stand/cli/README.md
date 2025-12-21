# CLI Module

Модуль командной строки для запуска экспериментов RTS бенчмаркинга.

## Сборка

```bash
# Сборка runnable JAR с зависимостями
mvn -s .mvn/settings.xml -pl cli -am package

# Результат: cli/target/rts-stand.jar (~4MB)
```

## Использование

### Команда `run`

Запускает эксперимент согласно конфигурации YAML.

```bash
java -jar cli/target/rts-stand.jar run \
  --config configs/experiment-null.yaml \
  --out runs \
  --git-commit abc123
```

**Параметры:**

- `--config, -c` - путь к конфигурационному YAML файлу (обязательно)
- `--out, -o` - директория для сохранения результатов (по умолчанию: `runs`)
- `--git-commit` - git commit hash для отслеживания версии (опционально)

### Пример конфига

`configs/experiment-null.yaml`:

```yaml
engineId: null-engine
maps:
  - map-8x8
  - map-16x16
unitSetId: standard-units
factions:
  - faction-a
  - faction-b
bots:
  - bot-random
  - bot-passive
  - bot-aggressive
repeats: 10
maxTicks: 1000
seedPolicy: DETERMINISTIC
parallelism: 4
logging:
  verbose: false
  saveReplays: false
  saveTraces: false
```

## Процесс выполнения

### 1. Загрузка конфигурации

Читает `ExperimentSpec` из YAML файла.

### 2. Вычисление fingerprint

Создает `RunFingerprint`:
- SHA-256 хеш конфигурации
- Timestamp
- Git commit (опционально)
- Версия движка

### 3. Запуск эксперимента

- Создает движок (пока только `NullEngine`)
- Инициализирует `BatchRunner` с заданным параллелизмом
- Генерирует все комбинации матчей:
  - Каждая карта × каждая пара ботов × N повторов
- Запускает матчи параллельно
- Собирает результаты

### 4. Сохранение результатов

Создает директорию: `runs/{timestamp}_{hash}/`

**Файлы:**

#### `run.json`

Метаданные запуска + исходная конфигурация.

```json
{
  "fingerprint": {
    "hash": "cb2a836f...",
    "createdAt": "2025-12-21T16:08:16Z",
    "configHash": "...",
    "engineVersion": "null-engine-1.0"
  },
  "config": {
    "engineId": "null-engine",
    "bots": ["bot1", "bot2"],
    ...
  }
}
```

#### `matches.csv`

Результаты каждого матча (одна строка = один матч).

```csv
matchId,winner,ticks,endReason,resourcesA,resourcesB,unitsA,unitsB,killsA,killsB,actionsA,actionsB,errors
match-map-8x8-bot-random-vs-bot-passive-r0,A,707,VICTORY,1369,823,9,4,9,14,417,240,
match-map-8x8-bot-random-vs-bot-passive-r1,DRAW,910,VICTORY,1489,1917,9,9,1,13,437,57,
...
```

**Колонки:**
- `matchId` - уникальный ID матча
- `winner` - A/B/DRAW
- `ticks` - длительность в тиках
- `endReason` - VICTORY/MAX_TICKS_REACHED/TIMEOUT/ERROR/MUTUAL_DESTRUCTION
- `resourcesA/B` - итоговые ресурсы
- `unitsA/B` - количество юнитов
- `killsA/B` - убийства
- `actionsA/B` - действий выполнено
- `errors` - сообщения об ошибках (если есть)

#### `summary.json`

Агрегированная статистика.

```json
{
  "totalMatches": 60,
  "bots": ["bot-random", "bot-passive", "bot-aggressive"],
  "winrates": {
    "bot-random": {
      "bot-passive": {
        "wins": 12,
        "losses": 5,
        "draws": 3,
        "winrate": "0.60"
      },
      "bot-aggressive": {...}
    },
    ...
  },
  "aggregates": {
    "avgTicks": 747.0,
    "endReasons": {
      "VICTORY": 60
    }
  }
}
```

## Производительность

**Пример запуска:**
- 3 бота, 2 карты, 10 повторов
- = 60 матчей (3 пары × 2 карты × 10 повторов)
- Время: **~35ms** с NullEngine
- Параллелизм: 4 потока

## Архитектура

### Модули

```
CLI (Main + RunCommand)
  ↓
BatchRunner (runner модуль)
  ↓
GameEngine (engine-api)
  ↓
NullEngine / MicroRtsEngine
```

### BatchRunner

Основная логика выполнения:

```java
public class BatchRunner {
    public RunResult runExperiment(ExperimentSpec spec) {
        // 1. Генерирует все MatchSpec
        List<MatchSpec> matches = generateMatchSpecs(spec);
        
        // 2. Запускает параллельно
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        List<MatchResult> results = runMatches(matches, executor);
        
        // 3. Возвращает результаты
        return new RunResult(spec, results);
    }
}
```

**Генерация матчей:**
- Round-robin: каждый бот играет с каждым
- Для каждой карты
- N повторов с детерминированными seeds

**Параллелизм:**
- `ExecutorService` с фиксированным пулом потоков
- Независимые матчи выполняются одновременно

### CSV Writer

Простая реализация без внешних библиотек:

```java
try (BufferedWriter writer = Files.newBufferedWriter(path)) {
    writer.write("header1,header2,header3\n");
    for (Item item : items) {
        writer.write(csvEscape(item.field1) + ",");
        writer.write(csvEscape(item.field2) + "\n");
    }
}

String csvEscape(String value) {
    if (value.contains(",") || value.contains("\"")) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
    return value;
}
```

## Maven Shade Plugin

Создает "fat JAR" со всеми зависимостями:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>
    <version>3.5.1</version>
    <configuration>
        <transformers>
            <transformer implementation="...ManifestResourceTransformer">
                <mainClass>com.mycompany.rtsstand.cli.Main</mainClass>
            </transformer>
        </transformers>
        <finalName>rts-stand</finalName>
    </configuration>
</plugin>
```

**Результат:**
- `cli-1.0.0-SNAPSHOT.jar` - обычный JAR (~12KB)
- `rts-stand.jar` - fat JAR со всеми зависимостями (~4MB)

## Примеры

### Базовый запуск

```bash
java -jar cli/target/rts-stand.jar run \
  --config configs/experiment-null.yaml
```

Результаты в `runs/2025-12-21T16-08-16_cb2a836f/`

### С кастомной output директорией

```bash
java -jar cli/target/rts-stand.jar run \
  --config configs/my-experiment.yaml \
  --out /path/to/results
```

### С git commit

```bash
COMMIT=$(git rev-parse --short HEAD)
java -jar cli/target/rts-stand.jar run \
  --config configs/experiment.yaml \
  --git-commit $COMMIT
```

### Анализ результатов

```bash
# Количество матчей
wc -l runs/*/matches.csv

# Распределение победителей
cut -d, -f2 runs/*/matches.csv | sort | uniq -c

# Средняя длительность
awk -F, 'NR>1 {sum+=$3; count++} END {print sum/count}' runs/*/matches.csv

# Просмотр summary
cat runs/2025-12-21T*/summary.json | jq .
```

## Зависимости

- stand-core (DTO, fingerprints)
- engine-api (GameEngine, BotController)
- runner (BatchRunner)
- metrics (сбор статистики)
- reporting (экспорт результатов)
- assets (загрузка конфигов)
- bots-builtin (простые боты)
- engine-microrts (заглушка)
- picocli (CLI фреймворк)
- jackson (YAML/JSON)
- logback (логирование)

## Тесты

Обновлены тесты CLI:

```java
@Test
void testCommandLineHelp() {
    Main main = new Main();
    CommandLine cmd = new CommandLine(main);
    int exitCode = cmd.execute("--help");
    assertEquals(0, exitCode);
}
```

## Критерии готовности

✅ **Выполнено:**

1. ✅ Команда `run` с picocli
2. ✅ Загрузка ExperimentSpec из YAML
3. ✅ Вычисление RunFingerprint
4. ✅ BatchRunner с NullEngine
5. ✅ Сохранение результатов:
   - run.json (fingerprint + config)
   - matches.csv (все матчи)
   - summary.json (агрегаты + winrate matrix)
6. ✅ CSV writer без внешних либ
7. ✅ Пример configs/experiment-null.yaml
8. ✅ Maven shade plugin для runnable JAR
9. ✅ После запуска создаются файлы в out директории

**Результаты:**
```
mvn -q -pl cli -am package
# → создает cli/target/rts-stand.jar

java -jar cli/target/rts-stand.jar run --config configs/experiment-null.yaml
# → создает runs/{timestamp}_{hash}/
#   ├── run.json
#   ├── matches.csv
#   └── summary.json

BUILD SUCCESS
60 матчей за 35ms
```

