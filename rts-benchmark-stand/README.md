# RTS Benchmark Stand

Система автоматической балансировки параметров RTS игр на основе многокритериальной оптимизации.

## Возможности

- **Многокритериальная оптимизация** (NSGA-II): fairness, diversity, APM, duration
- **Формальная верификация**: статический анализ + UPPAAL model checking
- **Self-play симуляции** для оценки баланса (round-robin турниры)
- **Интерактивный dashboard** с визуализацией Парето-фронта
- **Детерминированная воспроизводимость** всех экспериментов
- **Параллельное выполнение** матчей и оценки кандидатов

## Требования

- Java 21 или выше
- Maven 3.6.3 или выше
- UPPAAL (опционально, для model checking)

## Структура проекта

Проект организован как Maven multi-module:

### Ядро системы
- **stand-core** - основные модели, DTO и идентификаторы
- **engine-api** - интерфейсы игрового движка
- **engine-microrts** - адаптер для microRTS
- **microrts-engine** - встроенный игровой движок microRTS
- **bots-api** - интерфейсы ботов
- **bots-builtin** - встроенные боты (Random, Passive, Aggressive, Defensive)
- **assets** - загрузка карт, юнитов и фракций

### Оптимизация и верификация
- **optimizer** - NSGA-II оптимизатор
- **balance-ir** - промежуточное представление параметров
- **model-extractor** - извлечение параметров из YAML
- **verifier-api** - интерфейсы верификаторов
- **verifier-static** - статическая верификация (HP > 0, cost ≥ 0, etc.)
- **verifier-uppaal** - model checking через UPPAAL

### Выполнение и отчеты
- **tournament** - расписание матчей и турниры
- **runner** - параллельный запуск матчей
- **metrics** - сбор метрик (winrate matrix, diversity, APM proxy)
- **reporting** - экспорт в CSV/JSON
- **reporting-dashboard** - HTML dashboard с интерактивными графиками
- **pipeline** - оркестрация optimize pipeline
- **cli** - командная строка (picocli)

## Сборка проекта

Проект использует локальный `settings.xml` для изоляции от глобальных настроек Maven.

### Полная сборка

```bash
mvn -s .mvn/settings.xml clean install
```

### Сборка без тестов

```bash
mvn -s .mvn/settings.xml clean install -DskipTests
```

### Запуск тестов

```bash
mvn -s .mvn/settings.xml test
```

или тихий режим:

```bash
mvn -q -s .mvn/settings.xml test
```

> **Примечание**: Флаг `-s .mvn/settings.xml` необходим для использования локальных настроек Maven и обеспечения корректной работы независимо от глобальной конфигурации.

## Быстрый старт

### 1. Сборка проекта

```bash
mvn -s .mvn/settings.xml clean install -DskipTests
```

### 2. Запуск оптимизации

```bash
./run-optimize.sh configs/optimize-fast-test.yaml
```

Или через Maven:

```bash
mvn -s .mvn/settings.xml -pl cli exec:java \
  -Dexec.mainClass="com.mycompany.rtsstand.cli.Main" \
  -Dexec.args="optimize configs/optimize-fast-test.yaml"
```

### 3. Результаты

- Логи: `logs/pipeline.log`, `logs/optimizer.log`
- Результаты: `runs/<timestamp>/`
- Dashboard: `runs/<timestamp>/dashboard.html` (открыть в браузере)

## Доступные конфигурации

- **optimize-fast-test.yaml** - быстрый тест (2 evaluations, ~1 мин)
- **optimize-fast-diverse.yaml** - средний прогон (20 evaluations, ~15-30 мин)
- **optimize-realistic.yaml** - полная оптимизация (100 evaluations, ~10-24 часа)
- **optimize-microrts.yaml** - расширенный набор карт и ботов
- **experiment-microrts.yaml** - специальные эксперименты

## Основные команды CLI

```bash
# Показать справку
java -jar cli/target/rts-stand-cli.jar --help

# Запустить оптимизацию
java -jar cli/target/rts-stand-cli.jar optimize <config.yaml>

# Опции:
#   -p, --parallelism <N>  - параллелизм (по умолчанию: кол-во ядер)
#   -v, --verbose          - подробный вывод
#   --uppaal-path <path>   - путь к UPPAAL (если нужна верификация)
```