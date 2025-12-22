package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParameterVector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Простая online-поддержка недоминируемого архива (для прогресс-логов).
 *
 * Конвенция целей:
 * - fairness: min
 * - diversity: max
 * - apmProxy: min
 * - avgDuration: min
 */
final class OnlineParetoArchive {

    record Entry(ParameterVector p, ObjectiveVector o) {
    }

    private final List<Entry> front = new ArrayList<>();

    synchronized int size() {
        return front.size();
    }

    synchronized void consider(ParameterVector p, ObjectiveVector o) {
        Objects.requireNonNull(p, "p");
        Objects.requireNonNull(o, "o");
        if (o.values() == null || o.values().size() < 4) return;

        Entry cand = new Entry(p, o);

        // Если кандидат доминируем — не добавляем
        for (Entry e : front) {
            if (dominates(e.o, cand.o)) {
                return;
            }
        }

        // Удаляем все, что доминируется кандидатом
        for (Iterator<Entry> it = front.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            if (dominates(cand.o, e.o)) {
                it.remove();
            }
        }
        front.add(cand);
    }

    /**
     * true если a доминирует b.
     */
    private static boolean dominates(ObjectiveVector a, ObjectiveVector b) {
        double af = a.values().get(0);
        double ad = a.values().get(1);
        double aa = a.values().get(2);
        double at = a.values().get(3);

        double bf = b.values().get(0);
        double bd = b.values().get(1);
        double ba = b.values().get(2);
        double bt = b.values().get(3);

        // Минимизируем: fairness, apm, duration
        // Максимизируем: diversity
        boolean notWorse = af <= bf && aa <= ba && at <= bt && ad >= bd;
        boolean strictlyBetter = af < bf || aa < ba || at < bt || ad > bd;
        return notWorse && strictlyBetter;
    }
}


