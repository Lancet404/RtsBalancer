package com.mycompany.rtsstand.pipeline.optimize;

import com.mycompany.rtsstand.balance.ir.ParetoEntry;

import java.nio.file.Path;
import java.util.List;

/**
 * Артефакты выполненного optimize запуска.
 */
public record RunArtifacts(
        String runId,
        Path runDir,
        List<ParetoEntry> pareto
) {
}


