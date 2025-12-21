package com.mycompany.rtsstand.metrics;

import com.mycompany.rtsstand.core.EndReason;
import com.mycompany.rtsstand.core.MatchResult;
import com.mycompany.rtsstand.core.Winner;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для MatchMetricsComputer.
 */
class MatchMetricsComputerTest {

    private final MatchMetricsComputer computer = new MatchMetricsComputer();

    @Test
    void testGetDuration() {
        MatchResult result = createResult(Winner.A, 150);
        assertEquals(150, computer.getDuration(result));
    }

    @Test
    void testGetApmProxyA() {
        // 100 actions за 50 ticks = (100/50)*1000 = 2000
        MatchResult result = createResult(Winner.A, 50, 100, 75);
        assertEquals(2000.0, computer.getApmProxyA(result), 0.01);
    }

    @Test
    void testGetApmProxyB() {
        // 75 actions за 50 ticks = (75/50)*1000 = 1500
        MatchResult result = createResult(Winner.B, 50, 100, 75);
        assertEquals(1500.0, computer.getApmProxyB(result), 0.01);
    }

    @Test
    void testGetApmProxyZeroTicks() {
        MatchResult result = createResult(Winner.DRAW, 0, 50, 50);
        assertEquals(0.0, computer.getApmProxyA(result));
        assertEquals(0.0, computer.getApmProxyB(result));
    }

    @Test
    void testIsWinnerA() {
        MatchResult resultA = createResult(Winner.A, 100);
        MatchResult resultB = createResult(Winner.B, 100);
        MatchResult resultDraw = createResult(Winner.DRAW, 100);
        
        assertTrue(computer.isWinnerA(resultA));
        assertFalse(computer.isWinnerA(resultB));
        assertFalse(computer.isWinnerA(resultDraw));
    }

    @Test
    void testIsWinnerB() {
        MatchResult resultA = createResult(Winner.A, 100);
        MatchResult resultB = createResult(Winner.B, 100);
        MatchResult resultDraw = createResult(Winner.DRAW, 100);
        
        assertFalse(computer.isWinnerB(resultA));
        assertTrue(computer.isWinnerB(resultB));
        assertFalse(computer.isWinnerB(resultDraw));
    }

    @Test
    void testIsDraw() {
        MatchResult resultA = createResult(Winner.A, 100);
        MatchResult resultB = createResult(Winner.B, 100);
        MatchResult resultDraw = createResult(Winner.DRAW, 100);
        
        assertFalse(computer.isDraw(resultA));
        assertFalse(computer.isDraw(resultB));
        assertTrue(computer.isDraw(resultDraw));
    }

    @Test
    void testGetErrorCount() {
        MatchResult noErrors = createResultWithErrors(Winner.A, 100, Collections.emptyList());
        MatchResult oneError = createResultWithErrors(Winner.A, 100, List.of("error1"));
        MatchResult twoErrors = createResultWithErrors(Winner.A, 100, List.of("error1", "error2"));
        
        assertEquals(0, computer.getErrorCount(noErrors));
        assertEquals(1, computer.getErrorCount(oneError));
        assertEquals(2, computer.getErrorCount(twoErrors));
    }

    @Test
    void testHasErrors() {
        MatchResult noErrors = createResultWithErrors(Winner.A, 100, Collections.emptyList());
        MatchResult withErrors = createResultWithErrors(Winner.A, 100, List.of("error"));
        
        assertFalse(computer.hasErrors(noErrors));
        assertTrue(computer.hasErrors(withErrors));
    }

    // Helper methods

    private MatchResult createResult(Winner winner, int ticks) {
        return createResult(winner, ticks, 50, 50);
    }

    private MatchResult createResult(Winner winner, int ticks, int actionsA, int actionsB) {
        return new MatchResult(
                "test-match",
                winner,
                ticks,
                EndReason.VICTORY,
                new MatchResult.MatchStats(100, 100, 10, 10, 5, 5, actionsA, actionsB),
                Collections.emptyList()
        );
    }

    private MatchResult createResultWithErrors(Winner winner, int ticks, List<String> errors) {
        return new MatchResult(
                "test-match",
                winner,
                ticks,
                EndReason.VICTORY,
                new MatchResult.MatchStats(100, 100, 10, 10, 5, 5, 50, 50),
                errors
        );
    }
}

