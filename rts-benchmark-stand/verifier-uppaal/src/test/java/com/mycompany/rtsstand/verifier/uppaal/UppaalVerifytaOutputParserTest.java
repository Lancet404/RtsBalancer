package com.mycompany.rtsstand.verifier.uppaal;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UppaalVerifytaOutputParserTest {

    @Test
    void parse_mapsSatisfiedResults_inOrder() {
        String stdout = """
                Verifying property 1 at 0:00:00
                Property is satisfied.
                Verifying property 2 at 0:00:00
                Property is NOT satisfied.
                """;

        List<UppaalQuery> queries = List.of(
                new UppaalQuery("q1", "A[] not deadlock"),
                new UppaalQuery("q2", "A[] x<=0")
        );

        var res = UppaalVerifytaOutputParser.parse(stdout, queries);
        assertTrue(res.ok());
        assertEquals(1, res.failures().size());
        assertEquals("q2", res.failures().get(0).query().id());
    }

    @Test
    void parse_errorsWhenCountsMismatch() {
        String stdout = "Property is satisfied.";
        List<UppaalQuery> queries = List.of(
                new UppaalQuery("q1", "A[] not deadlock"),
                new UppaalQuery("q2", "A[] x<=0")
        );

        var res = UppaalVerifytaOutputParser.parse(stdout, queries);
        assertEquals(false, res.ok());
        assertTrue(res.error().contains("results"));
    }
}


