package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.matching.LongestCommonContiguousMatcher;
import com.mariabekiarova.docsimilarity.matching.Passage;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.ComparisonResult;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.similarity.LcsSimilarity;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ComparisonService {
    private final AnalysisLimits limits;
    private final TextPreprocessor preprocessing = new TextPreprocessor();

    public ComparisonService() {
        this(AnalysisLimits.DEFAULT);
    }

    public ComparisonService(AnalysisLimits limits) {
        this.limits = Objects.requireNonNull(limits);
    }

    public ComparisonResult compare(String first, String second, TokenizationStrategy strategy,
                                    TextProcessingOptions options, Metric metric) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(metric, "metric");

        if (metric == Metric.LCS) {
            limits.checkDocument(first);
            limits.checkDocument(second);
        }
        return compareTokens(preprocessing.prepare(first, strategy, options),
                preprocessing.prepare(second, strategy, options), strategy, metric);
    }

    ComparisonResult compareTokens(List<String> a, List<String> b, TokenizationStrategy strategy, Metric metric) {
        var scorer = metric == Metric.LCS ? new LcsSimilarity(limits) : metric.implementation();
        double score = scorer.score(a, b);
        return new ComparisonResult(metric, strategy, score, a.size(), b.size());
    }

    public Optional<Passage> longestPassage(String first, String second, TokenizationStrategy strategy,
                                            TextProcessingOptions options, int minimum) {
        limits.checkDocument(first);
        limits.checkDocument(second);
        return new LongestCommonContiguousMatcher(limits).find(
                preprocessing.prepare(first, strategy, options),
                preprocessing.prepare(second, strategy, options), minimum);
    }
}
