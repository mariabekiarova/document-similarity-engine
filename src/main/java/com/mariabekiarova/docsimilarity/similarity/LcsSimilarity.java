package com.mariabekiarova.docsimilarity.similarity;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;

import java.util.List;
import java.util.Objects;

public final class LcsSimilarity implements SimilarityMetric {
    private final AnalysisLimits limits;

    public LcsSimilarity() {
        this(AnalysisLimits.DEFAULT);
    }

    public LcsSimilarity(AnalysisLimits limits) {
        this.limits = Objects.requireNonNull(limits);
    }

    @Override
    public double score(List<String> first, List<String> second) {
        limits.checkSequences(first, second);
        if (first.isEmpty() || second.isEmpty()) {
            return 0.0;
        }
        var columns = first.size() <= second.size() ? first : second;
        var rows = columns == first ? second : first;
        int[] lengths = new int[columns.size()];
        for (String row : rows) {
            int diagonal = 0;
            int left = 0;
            int j = 0;
            for (String column : columns) {
                int above = lengths[j];
                left = row.equals(column) ? diagonal + 1 : Math.max(left, above);
                lengths[j++] = left;
                diagonal = above;
            }
        }
        return 2.0 * lengths[lengths.length - 1] / ((long) first.size() + second.size());
    }
}
