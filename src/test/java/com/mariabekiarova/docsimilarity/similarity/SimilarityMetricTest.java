package com.mariabekiarova.docsimilarity.similarity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimilarityMetricTest {
    private static final double EPSILON = 1e-12;

    @ParameterizedTest
    @EnumSource(Metric.class)
    void commonCases(Metric metric) {
        var scorer = metric.implementation();
        var a = List.of("a", "a", "b");
        assertScore(scorer, a, a, 1);
        assertScore(scorer, a, List.of("b", "a", "a"), metric == Metric.LCS ? 2.0 / 3 : 1);
        assertScore(scorer, a, List.of("c"), 0);
        assertScore(scorer, a, List.of(), 0);
        assertScore(scorer, List.of(), List.of(), 0);
    }

    @ParameterizedTest
    @EnumSource(Metric.class)
    void rejectsNullEvenOppositeAnEmptyDocument(Metric metric) {
        var scorer = metric.implementation();
        assertThrows(NullPointerException.class, () -> scorer.score(null, List.of()));
        assertThrows(NullPointerException.class, () -> scorer.score(List.of(), null));
        assertThrows(NullPointerException.class, () -> scorer.score(List.of(), Arrays.asList("a", null)));
    }

    @Test
    void twoSharedTermsInAUnionOfFour() {
        assertScore(new JaccardSimilarity(), List.of("Java", "Python", "SQL"),
                List.of("Java", "Python", "React", "React"), 0.5);
    }

    @Test
    void cosineCountsRepetitions() {
        assertScore(new CosineSimilarity(), List.of("Java", "Java", "Python"),
                List.of("Java", "Python", "Python"), 0.8);
    }

    @Test
    void cosineIncludesUnsharedTermsInBothNorms() {
        assertScore(new CosineSimilarity(), List.of("a", "b"), List.of("b", "c", "d"),
                1 / Math.sqrt(6));
    }

    @Test
    void proportionalVectorsHaveTheSameDirection() {
        assertScore(new CosineSimilarity(), List.of("a", "b"), List.of("a", "a", "b", "b"), 1);
    }

    @Test
    void productsExceedSignedIntegerRange() {
        assertScore(new CosineSimilarity(), Collections.nCopies(70_000, "x"),
                Collections.nCopies(50_000, "x"), 1);
    }

    private static void assertScore(SimilarityMetric metric, List<String> a, List<String> b, double expected) {
        double score = metric.score(a, b);
        assertTrue(Double.isFinite(score) && score >= 0 && score <= 1);
        assertEquals(expected, score, EPSILON);
        assertEquals(score, metric.score(b, a), EPSILON);
    }
}
