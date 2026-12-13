package com.mariabekiarova.docsimilarity.model;

import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class ComparisonResultTest {
    @Test
    void rejectsInvalidMetadataAndScores() {
        var metric = Metric.COSINE;
        var strategy = TokenizationStrategy.WORD;
        for (double score : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -0.1, 1.1}) {
            assertThrows(IllegalArgumentException.class, () -> new ComparisonResult(metric, strategy, score, 1, 1));
        }
        assertThrows(IllegalArgumentException.class, () -> new ComparisonResult(metric, strategy, 0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ComparisonResult(metric, strategy, 0, 0, -1));
        assertThrows(NullPointerException.class, () -> new ComparisonResult(null, strategy, 0, 0, 0));
        assertThrows(NullPointerException.class, () -> new ComparisonResult(metric, null, 0, 0, 0));
    }
}
