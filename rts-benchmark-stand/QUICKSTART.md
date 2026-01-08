# Быстрый старт

## Требования

- **Java 21** или выше
- **Maven 3.6.3** или выше
- **UPPAAL** (опционально, для model checking)

## Шаг 1: Сборка проекта

```bash
# Полная сборка с тестами
mvn -s .mvn/settings.xml clean install

# Быстрая сборка без тестов
mvn -s .mvn/settings.xml clean install -DskipTests
```

## Шаг 2: Запуск оптимизации

### Вариант A: Скрипт (рекомендуется)

```bash
# Быстрый тест (~1 минута)
./run-optimize.sh configs/optimize-fast-test.yaml

# Средний прогон (~15-30 минут)
./run-optimize.sh configs/optimize-fast-diverse.yaml

# Полная оптимизация (~10-24 часа)
./run-optimize.sh configs/optimize-realistic.yaml
```

### Вариант B: Напрямую через JAR

```bash
java -jar cli/target/rts-stand-cli.jar optimize configs/optimize-fast-test.yaml
```

### Вариант C: Через Maven

```bash
mvn -s .mvn/settings.xml -pl cli exec:java \
  -Dexec.mainClass="com.mycompany.rtsstand.cli.Main" \
  -Dexec.args="optimize configs/optimize-fast-test.yaml"
```

## Шаг 3: Просмотр результатов

После завершения оптимизации:

```bash
# Результаты сохранены в
ls -la runs/

# Открыть dashboard в браузере
open runs/<timestamp>/dashboard.html
```

**Dashboard содержит:**
- Парето-фронт в 3D (fairness, diversity, duration)
- Таблицу всех кандидатов с метриками
- Winrate матрицы
- Карту доминирования решений

## Что происходит при запуске

### Optimize Pipeline

1. **Model Extraction** - загрузка параметров из YAML
2. **NSGA-II Initialization** - генерация начальной популяции (Latin Hypercube Sampling)
3. **Verification Loop:**
   - Static verification (HP > 0, cost ≥ 0, speed valid)
   - UPPAAL verification (deadlock-free, temporal properties) - опционально
4. **Self-Play Evaluation:**
   - Round-robin турнир между ботами
   - Параллельное выполнение матчей
   - Сбор статистики (winrate, actions, duration)
5. **Metrics Calculation:**
   - Fairness: max deviation от 50/50 winrate
   - Diversity: энтропия распределения стратегий
   - APM Proxy: среднее количество действий
   - Duration: средняя длительность игр
6. **Selection & Evolution:**
   - Pareto dominance ranking
   - Crowding distance для разнообразия
   - Генерация следующего поколения
7. **Report Generation:**
   - Экспорт в CSV/JSON
   - Интерактивный HTML dashboard

## Структура конфигурации

```yaml
experiment:
  evaluations: 20              # Количество оценок кандидатов
  parallelism: 8               # Параллельных матчей
  seed: 42                     # Seed для воспроизводимости
  
optimization:
  parameters:                  # Оптимизируемые параметры
    - name: Worker.hp
      min: 1
      max: 3
      step: 1
    - name: Worker.cost
      min: 1
      max: 3
      step: 1
    # ... другие параметры
  
  objectives:                  # Целевые метрики
    - fairness                 # minimize
    - diversity                # maximize
    - apmProxy                 # minimize
    - avgDuration              # minimize
    
selfplay:
  bots: [random, passive, aggressive, defensive]
  maps: [basesWorkers8x8, NoWhereToRun9x8]
  factions: [SimpleUnits, BarracksUnits]
  gamesPerMatchup: 2
  swapSides: true
```

## Доступные конфигурации

| Файл | Evaluations | Время | Описание |
|------|-------------|-------|----------|
| `optimize-fast-test.yaml` | 2 | ~1 мин | Проверка работоспособности |
| `optimize-fast-diverse.yaml` | 20 | ~15-30 мин | Быстрая оптимизация |
| `optimize-realistic.yaml` | 100 | ~10-24 ч | Полная оптимизация |
| `optimize-microrts.yaml` | 50 | ~5-12 ч | Расширенный набор |
| `experiment-microrts.yaml` | 20 | ~30 мин | Специальные эксперименты |

## Анализ результатов

### Логи

```bash
# Основной лог pipeline
tail -f logs/pipeline.log

# Лог оптимизатора (NSGA-II)
tail -f logs/optimizer.log

# Лог self-play матчей
tail -f logs/selfplay.log

# Лог верификатора
tail -f logs/verifier.log
```

### Dashboard

HTML dashboard содержит:

- **3D Pareto Front** - визуализация недоминируемых решений
- **Candidates Table** - все кандидаты с метриками и параметрами
- **Winrate Matrix** - результаты турнирных матчей
- **Dominance Map** - отношения доминирования между решениями

### Экспорт данных

```bash
# Результаты в runs/<timestamp>/
ls runs/<timestamp>/

candidates.csv          # Все кандидаты с метриками
summary.json           # Итоговая статистика
dashboard.html         # Интерактивный dashboard
config.yaml           # Копия конфигурации
```

## Полезные команды

```bash
# Тестирование всех модулей
mvn -s .mvn/settings.xml test

# Пересборка конкретного модуля
mvn -s .mvn/settings.xml -pl optimizer clean install

# Справка CLI
java -jar cli/target/rts-stand-cli.jar --help

# Запуск с custom параметрами
java -jar cli/target/rts-stand-cli.jar optimize \
  --parallelism 16 \
  --verbose \
  configs/optimize-fast-diverse.yaml

# Дерево зависимостей
mvn -s .mvn/settings.xml dependency:tree

# Анализ размера собранных JAR
ls -lh */target/*.jar
```

