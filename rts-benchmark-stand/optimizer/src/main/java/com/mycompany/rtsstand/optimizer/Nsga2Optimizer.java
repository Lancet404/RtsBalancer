package com.mycompany.rtsstand.optimizer;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterVector;
import com.mycompany.rtsstand.balance.ir.VerificationResult;

import java.util.List;
import java.util.Map;

/**
 * Минимальная заглушка оркестрации NSGA-II.
 * <p>
 * Пока просто вычисляет цели и формирует архив Парето без операторов скрещивания/мутаций.
 */
public final class Nsga2Optimizer {

    private final ObjectiveEvaluator evaluator;

    public Nsga2Optimizer(ObjectiveEvaluator evaluator) {
        this.evaluator = evaluator;
    }

    public ParetoArchive run(List<ParameterVector> candidates) {
        ParetoArchive archive = new ParetoArchive();
        if (candidates == null) return archive;

        for (ParameterVector p : candidates) {
            ObjectiveVector objectives = evaluator.evaluate(p);
            archive.add(new ParetoEntry(
                    p,
                    objectives,
                    new VerificationResult(true, "optimizer-stub", List.of(), Map.of()),
                    Map.of("source", "nsga2-stub")
            ));
        }

        return archive;
    }
}


