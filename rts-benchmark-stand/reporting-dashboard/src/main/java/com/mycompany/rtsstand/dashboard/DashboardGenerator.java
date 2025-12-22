package com.mycompany.rtsstand.dashboard;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Генератор dashboard.html на основе артефактов pipeline.
 */
public final class DashboardGenerator {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();

    private DashboardGenerator() {
    }

    /**
     * Генерирует dashboard.html в runDir на основе:
     * - pareto.json (обязателен)
     * - summary.json (опционально)
     * - verifier_report.json (опционально)
     * - matches.csv (опционально)
     */
    public static void generate(Path runDir) throws IOException {
        List<ParetoEntry> pareto = readPareto(runDir.resolve("pareto.json"));
        RunSummary summary = readSummary(runDir.resolve("summary.json"));
        VerifierReport verifierReport = readVerifierReport(runDir.resolve("verifier_report.json"));
        List<MatchRecord> matches = readMatches(runDir.resolve("matches.csv"));

        String html = buildHtml(runDir.getFileName().toString(), pareto, summary, verifierReport, matches);
        Files.writeString(runDir.resolve("dashboard.html"), html, StandardCharsets.UTF_8);
    }

    private static List<ParetoEntry> readPareto(Path file) throws IOException {
        if (!Files.exists(file)) return List.of();
        return MAPPER.readValue(file.toFile(), new TypeReference<>() {
        });
    }

    private static RunSummary readSummary(Path file) throws IOException {
        if (!Files.exists(file)) return null;
        return MAPPER.readValue(file.toFile(), RunSummary.class);
    }

    private static VerifierReport readVerifierReport(Path file) throws IOException {
        if (!Files.exists(file)) return null;
        return MAPPER.readValue(file.toFile(), VerifierReport.class);
    }

    private static List<MatchRecord> readMatches(Path file) throws IOException {
        if (!Files.exists(file)) return List.of();
        List<MatchRecord> records = new ArrayList<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty()) return records;

        // Простой CSV-парсер (предполагаем: botA,botB,winner,duration,apmA,apmB)
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split(",");
            if (parts.length < 6) continue;
            try {
                records.add(new MatchRecord(
                        parts[0].trim(),
                        parts[1].trim(),
                        parts[2].trim(),
                        Double.parseDouble(parts[3].trim()),
                        Double.parseDouble(parts[4].trim()),
                        Double.parseDouble(parts[5].trim())
                ));
            } catch (NumberFormatException ignored) {
            }
        }
        return records;
    }

    private static String buildHtml(
            String runId,
            List<ParetoEntry> pareto,
            RunSummary summary,
            VerifierReport verifierReport,
            List<MatchRecord> matches
    ) {
        String paretoJson = toJsonString(pareto);
        String summaryJson = toJsonString(summary);
        String verifierJson = toJsonString(verifierReport);
        String matchesJson = toJsonString(matches);

        return """
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard — %s</title>
    <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js"></script>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
            background: #f5f7fa;
            color: #2c3e50;
            padding: 20px;
        }
        .container { max-width: 1400px; margin: 0 auto; }
        h1 { font-size: 2rem; margin-bottom: 10px; color: #34495e; }
        .header { background: white; padding: 20px; border-radius: 8px; margin-bottom: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
        .metrics { display: flex; gap: 15px; margin-top: 15px; flex-wrap: wrap; }
        .metric { background: #ecf0f1; padding: 12px 20px; border-radius: 6px; flex: 1; min-width: 150px; }
        .metric-label { font-size: 0.85rem; color: #7f8c8d; text-transform: uppercase; }
        .metric-value { font-size: 1.5rem; font-weight: bold; color: #2c3e50; margin-top: 4px; }
        .charts { display: grid; grid-template-columns: repeat(auto-fit, minmax(500px, 1fr)); gap: 20px; }
        .chart-card { background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
        .chart-card h2 { font-size: 1.2rem; margin-bottom: 15px; color: #34495e; }
        .chart-container { position: relative; height: 350px; }
        .not-available { text-align: center; padding: 50px; color: #95a5a6; font-style: italic; }
    </style>
</head>
<body>
    <div class="container">
        <div class="header">
            <h1>%s</h1>
            <div class="metrics" id="metricsContainer"></div>
        </div>
        
        <div class="charts">
            <div class="chart-card">
                <h2>Pareto Front: Fairness vs Diversity</h2>
                <div class="chart-container"><canvas id="paretoChart"></canvas></div>
            </div>
            
            <div class="chart-card">
                <h2>Winrate Matrix</h2>
                <div class="chart-container"><canvas id="winrateChart"></canvas></div>
            </div>
            
            <div class="chart-card">
                <h2>Match Duration Distribution</h2>
                <div class="chart-container"><canvas id="durationChart"></canvas></div>
            </div>
            
            <div class="chart-card">
                <h2>APM Comparison</h2>
                <div class="chart-container"><canvas id="apmChart"></canvas></div>
            </div>
            
            <div class="chart-card">
                <h2>Diversity by Usage</h2>
                <div class="chart-container" id="diversityContainer"></div>
            </div>
        </div>
    </div>

    <script>
        const paretoData = %s;
        const summaryData = %s;
        const verifierData = %s;
        const matchesData = %s;

        // Метрики в верхнем блоке
        function renderMetrics() {
            const container = document.getElementById('metricsContainer');
            const totalMatches = summaryData?.totalMatches || 0;
            const paretoSize = paretoData?.length || 0;
            const staticFails = verifierData?.staticFails || 0;
            const uppaalFails = verifierData?.uppaalFails || 0;
            const totalCandidates = verifierData?.totalCandidates || 0;
            const rejectionRate = totalCandidates > 0 
                ? Math.round(((staticFails + uppaalFails) / totalCandidates) * 100) 
                : 0;

            container.innerHTML = `
                <div class="metric">
                    <div class="metric-label">Total Matches</div>
                    <div class="metric-value">${totalMatches}</div>
                </div>
                <div class="metric">
                    <div class="metric-label">Pareto Solutions</div>
                    <div class="metric-value">${paretoSize}</div>
                </div>
                <div class="metric">
                    <div class="metric-label">Verifier Rejection</div>
                    <div class="metric-value">${rejectionRate}%%</div>
                </div>
                <div class="metric">
                    <div class="metric-label">Static Fails</div>
                    <div class="metric-value">${staticFails}</div>
                </div>
                <div class="metric">
                    <div class="metric-label">Uppaal Fails</div>
                    <div class="metric-value">${uppaalFails}</div>
                </div>
            `;
        }

        // График 1: Pareto scatter
        function renderParetoScatter() {
            if (!paretoData || paretoData.length === 0) {
                document.querySelector('#paretoChart').parentElement.innerHTML = '<div class="not-available">No Pareto data</div>';
                return;
            }

            const data = paretoData.map(e => {
                const obj = e.objectives?.values || [];
                return {
                    x: obj[0] || 0,          // fairness
                    y: obj[1] || 0,          // diversity
                    apm: obj[2] || 0,        // apmProxy (цвет)
                    params: JSON.stringify(e.parameters?.values || {}, null, 2)
                };
            });

            new Chart(document.getElementById('paretoChart'), {
                type: 'scatter',
                data: {
                    datasets: [{
                        label: 'Pareto Solutions',
                        data: data.map(d => ({ x: d.x, y: d.y })),
                        backgroundColor: data.map(d => {
                            const normalized = Math.min(d.apm / 10, 1);
                            return `rgba(255, ${Math.round(99 * (1 - normalized))}, 71, 0.7)`;
                        }),
                        borderColor: 'rgba(255, 99, 71, 1)',
                        pointRadius: 6,
                        pointHoverRadius: 8
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        tooltip: {
                            callbacks: {
                                afterLabel: (context) => {
                                    const d = data[context.dataIndex];
                                    return `APM: ${d.apm.toFixed(2)}\\nParams: ${d.params.substring(0, 100)}...`;
                                }
                            }
                        },
                        legend: { display: false }
                    },
                    scales: {
                        x: { title: { display: true, text: 'Fairness (min)' } },
                        y: { title: { display: true, text: 'Diversity (max)' } }
                    }
                }
            });
        }

        // График 2: Winrate Matrix (heatmap заглушка)
        function renderWinrateMatrix() {
            const winrates = summaryData?.winrates || {};
            const bots = Object.keys(winrates);

            if (bots.length === 0) {
                document.querySelector('#winrateChart').parentElement.innerHTML = '<div class="not-available">No winrate data</div>';
                return;
            }

            new Chart(document.getElementById('winrateChart'), {
                type: 'bar',
                data: {
                    labels: bots,
                    datasets: [{
                        label: 'Winrate',
                        data: bots.map(b => (winrates[b] * 100).toFixed(1)),
                        backgroundColor: 'rgba(54, 162, 235, 0.7)',
                        borderColor: 'rgba(54, 162, 235, 1)',
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        y: { 
                            title: { display: true, text: 'Winrate (%%)' },
                            beginAtZero: true,
                            max: 100
                        }
                    }
                }
            });
        }

        // График 3: Duration histogram
        function renderDurationHistogram() {
            if (!matchesData || matchesData.length === 0) {
                document.querySelector('#durationChart').parentElement.innerHTML = '<div class="not-available">No match data</div>';
                return;
            }

            const durations = matchesData.map(m => m.duration);
            const bins = 10;
            const min = Math.min(...durations);
            const max = Math.max(...durations);
            const step = (max - min) / bins;
            const histogram = Array(bins).fill(0);

            durations.forEach(d => {
                const idx = Math.min(Math.floor((d - min) / step), bins - 1);
                histogram[idx]++;
            });

            new Chart(document.getElementById('durationChart'), {
                type: 'bar',
                data: {
                    labels: histogram.map((_, i) => (min + i * step).toFixed(0)),
                    datasets: [{
                        label: 'Matches',
                        data: histogram,
                        backgroundColor: 'rgba(75, 192, 192, 0.7)',
                        borderColor: 'rgba(75, 192, 192, 1)',
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        x: { title: { display: true, text: 'Duration (cycles)' } },
                        y: { title: { display: true, text: 'Count' } }
                    }
                }
            });
        }

        // График 4: APM comparison
        function renderApmChart() {
            const avgApm = summaryData?.avgApm || {};
            const bots = Object.keys(avgApm);

            if (bots.length === 0) {
                document.querySelector('#apmChart').parentElement.innerHTML = '<div class="not-available">No APM data</div>';
                return;
            }

            new Chart(document.getElementById('apmChart'), {
                type: 'bar',
                data: {
                    labels: bots,
                    datasets: [{
                        label: 'Avg APM',
                        data: bots.map(b => avgApm[b].toFixed(2)),
                        backgroundColor: 'rgba(255, 206, 86, 0.7)',
                        borderColor: 'rgba(255, 206, 86, 1)',
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        y: { 
                            title: { display: true, text: 'APM' },
                            beginAtZero: true
                        }
                    }
                }
            });
        }

        // График 5: Diversity by usage
        function renderDiversityChart() {
            const diversity = summaryData?.diversityMetrics;
            if (!diversity || Object.keys(diversity).length === 0) {
                document.getElementById('diversityContainer').innerHTML = '<div class="not-available">Diversity metrics not available</div>';
                return;
            }

            const labels = Object.keys(diversity);
            const values = Object.values(diversity);

            const canvas = document.createElement('canvas');
            document.getElementById('diversityContainer').appendChild(canvas);

            new Chart(canvas, {
                type: 'bar',
                data: {
                    labels: labels,
                    datasets: [{
                        label: 'Usage',
                        data: values,
                        backgroundColor: 'rgba(153, 102, 255, 0.7)',
                        borderColor: 'rgba(153, 102, 255, 1)',
                        borderWidth: 1
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: { legend: { display: false } },
                    scales: {
                        y: { 
                            title: { display: true, text: 'Frequency' },
                            beginAtZero: true
                        }
                    }
                }
            });
        }

        // Инициализация
        renderMetrics();
        renderParetoScatter();
        renderWinrateMatrix();
        renderDurationHistogram();
        renderApmChart();
        renderDiversityChart();
    </script>
</body>
</html>
""".formatted(runId, runId, paretoJson, summaryJson, verifierJson, matchesJson);
    }

    private static String toJsonString(Object obj) {
        if (obj == null) return "null";
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            return "null";
        }
    }
}

