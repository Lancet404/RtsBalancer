package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.dashboard.MatchRecord;
import com.mycompany.rtsstand.dashboard.RunSummary;

import java.util.List;

/**
 * Результат self-play оценки кандидата.
 */
public record SelfPlayEvalResult(
        ObjectiveVector objectives,
        RunSummary summary,
        List<MatchRecord> matches
) {
}


