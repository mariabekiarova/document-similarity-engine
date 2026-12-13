package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.ComparisonResult;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.normalization.TextNormalizer;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.util.Objects;

public final class ComparisonService {
    private final TextNormalizer normalizer = new TextNormalizer();

    public ComparisonResult compare(String first, String second, TokenizationStrategy strategy,
                                    TextProcessingOptions options, Metric metric) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(metric, "metric");

        var tokenizer = strategy.tokenizer();
        var a = tokenizer.tokenize(normalizer.normalize(first, options));
        var b = tokenizer.tokenize(normalizer.normalize(second, options));
        double score = metric.implementation().score(a, b);
        return new ComparisonResult(metric, strategy, score, a.size(), b.size());
    }
}
