package com.mycompany.rtsstand.dashboard;

import java.util.List;
import java.util.Map;

/**
 * Статистика отказов верификаторов.
 */
public record VerifierReport(
        int totalCandidates,
        int staticFails,
        int uppaalFails,
        int passed,
        Map<String, Integer> topStaticFailReasons,  // propertyId -> count
        Map<String, Integer> topUppaalFailReasons,
        List<String> failExamples                   // несколько примеров параметров
) {
}

