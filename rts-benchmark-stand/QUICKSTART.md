# Быстрый старт

## Требования

- **Java 21** или выше
- **Maven 3.6.3** или выше

## Проверка работоспособности

```bash
# Сборка и тестирование
mvn -q -s .mvn/settings.xml test

# Должно вывести: BUILD SUCCESS
```

## Структура модулей

```
rts-benchmark-stand/
├── stand-core/          # ✅ Модели (MatchId, MatchResult)
├── engine-api/          # ✅ Интерфейс GameEngine
├── engine-microrts/     # 🚧 Адаптер microRTS (заглушка)
├── bots-api/            # ✅ Интерфейс Bot
├── bots-builtin/        # 🚧 RandomBot, PassiveBot (заглушки)
├── assets/              # 🚧 AssetLoader (заглушка)
├── tournament/          # ✅ TournamentScheduler
├── runner/              # 🚧 BatchRunner (заглушка)
├── metrics/             # ✅ MetricsCollector
├── reporting/           # 🚧 ReportExporter (заглушки CSV/JSON/HTML)
└── cli/                 # ✅ Main CLI (picocli)
```

## Текущий статус

✅ **Готово:**
- Maven multi-module структура
- Все POM файлы настроены
- Управление зависимостями через dependencyManagement
- JUnit 5 тесты во всех модулях
- CLI с picocli
- Логирование (SLF4J + Logback)
- Jackson для JSON/YAML

🚧 **Требует реализации:**
- Интеграция с microRTS
- Реализация ботов
- Загрузка ассетов
- Параллельный запуск матчей
- Экспорт отчетов

## Следующие шаги

1. **Интеграция microRTS:**
   ```xml
   <!-- Добавить в engine-microrts/pom.xml -->
   <dependency>
       <groupId>com.github.micrortsai</groupId>
       <artifactId>microrts</artifactId>
       <version>...</version>
   </dependency>
   ```

2. **Реализация ботов:**
   - Имплементировать интерфейс `Bot` в `bots-builtin`
   - Добавить AI логику

3. **Запуск матчей:**
   - Реализовать `BatchRunner.runBatch()`
   - Добавить ExecutorService для параллельности

4. **Отчеты:**
   - CSV: Apache Commons CSV
   - JSON: Jackson (уже подключен)
   - HTML: Freemarker или Thymeleaf

## Полезные команды

```bash
# Переключиться на Java 21 (если нужно)
source use-java-21.sh

# Быстрая пересборка одного модуля
mvn -s .mvn/settings.xml -pl stand-core clean install

# Сборка с пропуском тестов
mvn -s .mvn/settings.xml clean install -DskipTests

# Запуск CLI
mvn -s .mvn/settings.xml -pl cli exec:java -Dexec.mainClass="com.mycompany.rtsstand.cli.Main" -Dexec.args="--help"

# Дерево зависимостей
mvn -s .mvn/settings.xml dependency:tree

# Запуск команды с Java 21 (без source)
./use-java-21.sh mvn -s .mvn/settings.xml test
```

