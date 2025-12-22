package com.mycompany.rtsstand.verifier.staticverifier;

import com.mycompany.rtsstand.balance.ir.EnginePatch;
import com.mycompany.rtsstand.balance.ir.FormalModelBundle;
import com.mycompany.rtsstand.balance.ir.VerificationResult;
import com.mycompany.rtsstand.balance.ir.Violation;
import com.mycompany.rtsstand.verifier.Verifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Минимальная заглушка статического верификатора.
 * <p>
 * Сейчас проверяет только тривиальные условия на входном патче.
 */
public final class StaticVerifier implements Verifier {

    @Override
    public VerificationResult verify(FormalModelBundle model, EnginePatch patch) {
        List<Violation> violations = new ArrayList<>();

        if (patch == null || patch.scalarUpdates() == null) {
            violations.add(new Violation("patch.null", "Патч отсутствует"));
        } else {
            patch.scalarUpdates().forEach((k, v) -> {
                if (v == null) {
                    violations.add(new Violation("patch.value.null", "Значение параметра '%s' отсутствует".formatted(k)));
                } else if (Double.isNaN(v) || Double.isInfinite(v)) {
                    violations.add(new Violation("patch.value.nan", "Значение параметра '%s' некорректно".formatted(k)));
                }
            });
        }

        var ok = violations.isEmpty();
        var metrics = new HashMap<String, Double>();
        metrics.put("violations", (double) violations.size());

        return new VerificationResult(ok, List.copyOf(violations), metrics);
    }
}


