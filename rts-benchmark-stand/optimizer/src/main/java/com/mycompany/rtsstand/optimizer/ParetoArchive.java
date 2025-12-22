package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Архив недоминируемых решений.
 * <p>
 * Конвенция: все цели минимизируются (меньше = лучше).
 */
public final class ParetoArchive {

    private final List<ParetoEntry> entries = new ArrayList<>();

    public synchronized void add(ParetoEntry candidate) {
        if (candidate == null || candidate.objectives() == null) {
            return;
        }

        // Если кто-то доминирует кандидата — не добавляем.
        for (ParetoEntry existing : entries) {
            if (dominates(existing.objectives(), candidate.objectives())) {
                return;
            }
        }

        // Удаляем все решения, которые доминируются кандидатом.
        for (Iterator<ParetoEntry> it = entries.iterator(); it.hasNext(); ) {
            ParetoEntry existing = it.next();
            if (dominates(candidate.objectives(), existing.objectives())) {
                it.remove();
            }
        }

        entries.add(candidate);
    }

    public synchronized List<ParetoEntry> entries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    /**
     * Возвращает true, если a доминирует b (при минимизации).
     */
    static boolean dominates(ObjectiveVector a, ObjectiveVector b) {
        if (a == null || b == null) return false;
        if (a.values() == null || b.values() == null) return false;
        if (a.values().size() != b.values().size()) return false;

        boolean strictlyBetterInAtLeastOne = false;
        for (int i = 0; i < a.values().size(); i++) {
            double av = a.values().get(i);
            double bv = b.values().get(i);
            if (av > bv) {
                return false;
            }
            if (av < bv) {
                strictlyBetterInAtLeastOne = true;
            }
        }
        return strictlyBetterInAtLeastOne;
    }
}


