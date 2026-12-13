package com.mariabekiarova.docsimilarity;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplicationTest {
    @Test
    void startupPrintsTheVerifiedComparisonDemo() {
        var buffer = new ByteArrayOutputStream();
        try (var output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            Application.printStatus(output);
        }
        assertEquals(String.join(System.lineSeparator(), "DocSimilarity Engine",
                        "WORD JACCARD 1.000 (3 and 3 tokens)",
                        "WORD COSINE 0.800 (3 and 3 tokens)",
                        "WORD LCS 0.667 (3 and 3 tokens)",
                        "Passage A[1] B[0] [silver, moon]",
                        "LCS A-D 1.000", "LCS A-B 0.667", "LCS A-C 0.000", ""),
                buffer.toString(StandardCharsets.UTF_8));
    }
}
