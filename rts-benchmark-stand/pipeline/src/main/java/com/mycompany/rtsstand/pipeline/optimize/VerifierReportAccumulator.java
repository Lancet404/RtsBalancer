package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.VerificationResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Агрегирует статистику отказов верификаторов.
 *
 * Формат вывода совместим с reporting-dashboard.VerifierReport.
 */
final class VerifierReportAccumulator {

    private final AtomicInteger totalCandidates = new AtomicInteger(0);
    private final AtomicInteger passed = new AtomicInteger(0);
    private final AtomicInteger staticFails = new AtomicInteger(0);
    private final AtomicInteger uppaalFails = new AtomicInteger(0);

    private final ConcurrentHashMap<String, AtomicInteger> staticReasons = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> uppaalReasons = new ConcurrentHashMap<>();

    private final List<String> failExamples = new ArrayList<>();

    void onCandidateSeen() {
        totalCandidates.incrementAndGet();
    }

    void onPassed() {
        passed.incrementAndGet();
    }

    void onStaticFail(VerificationResult r, String example) {
        staticFails.incrementAndGet();
        addReasons(staticReasons, r);
        addExample(example);
    }

    void onUppaalFail(VerificationResult r, String example) {
        uppaalFails.incrementAndGet();
        addReasons(uppaalReasons, r);
        addExample(example);
    }

    private void addReasons(ConcurrentHashMap<String, AtomicInteger> map, VerificationResult r) {
        if (r == null || r.failedProperties() == null) return;
        for (var v : r.failedProperties()) {
            if (v == null || v.invariantId() == null) continue;
            map.computeIfAbsent(v.invariantId(), k -> new AtomicInteger(0)).incrementAndGet();
        }
    }

    private void addExample(String example) {
        if (example == null || example.isBlank()) return;
        if (failExamples.size() < 10) {
            failExamples.add(example);
        }
    }

    com.mycompany.rtsstand.dashboard.VerifierReport toDashboardReport() {
        return new com.mycompany.rtsstand.dashboard.VerifierReport(
                totalCandidates.get(),
                staticFails.get(),
                uppaalFails.get(),
                passed.get(),
                topK(staticReasons, 10),
                topK(uppaalReasons, 10),
                List.copyOf(failExamples)
        );
    }

    private static Map<String, Integer> topK(ConcurrentHashMap<String, AtomicInteger> m, int k) {
        var entries = m.entrySet().stream()
                .map(e -> Map.entry(e.getKey(), e.getValue().get()))
                .sorted(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(k)
                .toList();

        Map<String, Integer> out = new LinkedHashMap<>();
        for (var e : entries) out.put(e.getKey(), e.getValue());
        return out;
    }
}


