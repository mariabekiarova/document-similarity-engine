package com.mariabekiarova.docsimilarity.similarity;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class LcsSimilarityTest {
    private final LcsSimilarity lcs = new LcsSimilarity();

    @Test
    void skipsGapsAndCountsEachOccurrenceOnce() {
        assertEquals(0.75, lcs.score(List.of("java", "python", "sql"),
                List.of("java", "react", "python", "html", "sql")));
        assertEquals(0.5, lcs.score(List.of("a", "a"), List.of("a", "b")));
    }

    @Test
    void agreesWithFullMatrixOnSmallRepeatedAlphabets() {
        Random random = new Random(314159);
        for (int trial = 0; trial < 300; trial++) {
            var a = sequence(random);
            var b = new LinkedList<>(sequence(random));
            int[][] matrix = new int[a.size() + 1][b.size() + 1];
            for (int i = 1; i <= a.size(); i++) {
                for (int j = 1; j <= b.size(); j++) {
                    matrix[i][j] = a.get(i - 1).equals(b.get(j - 1))
                            ? matrix[i - 1][j - 1] + 1
                            : Math.max(matrix[i - 1][j], matrix[i][j - 1]);
                }
            }
            double expected = a.isEmpty() && b.isEmpty() ? 0
                    : 2.0 * matrix[a.size()][b.size()] / (a.size() + b.size());
            assertEquals(expected, lcs.score(a, b), 1e-12);
            assertEquals(expected, lcs.score(b, a), 1e-12);
        }
    }

    private List<String> sequence(Random random) {
        int length = random.nextInt(12);
        var tokens = new ArrayList<String>();
        for (int i = 0; i < length; i++) {
            tokens.add(String.valueOf(random.nextInt(3)));
        }
        return tokens;
    }

    @Test
    void guardsDirectAndEnumCallsBeforeLargeProducts() {
        var huge = Collections.nCopies(100_000, "a");
        assertThrows(IllegalArgumentException.class, () -> Metric.LCS.implementation().score(huge, huge));
        var limited = new LcsSimilarity(new AnalysisLimits(10, 2, 20, 2));
        assertThrows(IllegalArgumentException.class, () -> limited.score(List.of("a"), List.of("a", "b", "c")));
    }
}
