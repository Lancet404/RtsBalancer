# Reporting Dashboard

Модуль для генерации интерактивного HTML-дашборда с результатами оптимизации pipeline.

## Возможности

`DashboardGenerator` создаёт standalone `dashboard.html` на основе артефактов pipeline:

### Входные данные (файлы в `runDir`)

- **`pareto.json`** (обязателен) — список `ParetoEntry` с параметрами и целевыми функциями
- **`summary.json`** (опционально) — агрегаты SelfPlay: winrate, APM, длительность матчей, diversity metrics
- **`verifier_report.json`** (опционально) — статистика отказов верификаторов (static/uppaal)
- **`matches.csv`** (опционально) — детализация матчей для winrate matrix

### Графики

1. **Pareto Front Scatter**: fairness vs diversity, цвет по apmProxy, tooltip с параметрами
2. **Winrate Matrix**: heatmap или bar chart по ботам
3. **Match Duration Distribution**: histogram длительности матчей
4. **APM Comparison**: bar chart среднего APM по ботам
5. **Diversity by Usage**: bar chart частоты юнитов/стратегий (если данные доступны)

### Верхний блок метрик

- **RunFingerprint**: ID запуска
- **Total Matches**: количество матчей
- **Pareto Solutions**: размер Pareto-фронта
- **Verifier Rejection**: доля кандидатов, отсеянных верификаторами
- **Static Fails / Uppaal Fails**: количество отказов по типам

## Использование

### Программно

```java
import com.mycompany.rtsstand.dashboard.DashboardGenerator;
import java.nio.file.Path;

Path runDir = Path.of("runs/2025-12-22T10-30-00_nsga2");
DashboardGenerator.generate(runDir);
// Создаёт runs/2025-12-22T10-30-00_nsga2/dashboard.html
```

### Интеграция с Pipeline

`OptimizationPipeline` автоматически вызывает `DashboardGenerator.generate(outDir)` после завершения оптимизации.

```java
var pipeline = new OptimizationPipeline(extractor, staticVerifier, null, selfPlay);
Path runDir = pipeline.run(nsga2Config, Path.of("runs"));
// dashboard.html создаётся автоматически в runDir
```

### Просмотр

Откройте `dashboard.html` в браузере:

```bash
open runs/2025-12-22T10-30-00_nsga2/dashboard.html
```

Дашборд не требует веб-сервера, все зависимости (Chart.js) загружаются через CDN.

## Технические детали

- **HTML + inline JavaScript**: без сборщиков, без Node.js
- **Chart.js 4.4.0**: графики через CDN
- **Responsive**: адаптивная вёрстка для разных экранов
- **Graceful degradation**: если данные отсутствуют, показывается "not available" блок

## Пример структуры `summary.json`

```json
{
  "runId": "2025-12-22T10-30-00_nsga2",
  "totalMatches": 1000,
  "winrates": { "botA": 0.55, "botB": 0.45 },
  "totalWins": { "botA": 550, "botB": 450 },
  "avgDuration": 150.5,
  "medianDuration": 148.0,
  "p95Duration": 200.0,
  "avgApm": { "botA": 12.3, "botB": 10.8 },
  "diversityMetrics": {
    "worker": 50.0,
    "base": 30.0,
    "barracks": 20.0
  },
  "config": {
    "seed": 123,
    "populationSize": 40
  }
}
```

## Пример структуры `verifier_report.json`

```json
{
  "totalCandidates": 500,
  "staticFails": 120,
  "uppaalFails": 30,
  "passed": 350,
  "topStaticFailReasons": {
    "hp.positive": 50,
    "speed.limit": 70
  },
  "topUppaalFailReasons": {
    "deadlock": 30
  },
  "failExamples": [
    "x=0.1,y=0.05",
    "x=0.05,y=0.95"
  ]
}
```

## Тесты

`DashboardGeneratorTest` проверяет:
- Создание `dashboard.html`
- Наличие всех 5 графиков
- Корректность HTML-структуры
- Graceful degradation при отсутствии опциональных данных

Запуск:

```bash
mvn test -pl reporting-dashboard
```

