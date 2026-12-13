package com.mariabekiarova.docsimilarity.model;

import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.util.Objects;

public record ComparisonResult(Metric metric, TokenizationStrategy strategy, double score,
                               int tokenCountA, int tokenCountB) {
    public ComparisonResult {
        Objects.requireNonNull(metric, "metric");
        Objects.requireNonNull(strategy, "strategy");
        if (!Double.isFinite(score) || score < 0 || score > 1) {
            throw new IllegalArgumentException("Score must be finite and between zero and one");
        }
        if (tokenCountA < 0 || tokenCountB < 0) {
            throw new IllegalArgumentException("Token counts cannot be negative");
        }
    }
}
