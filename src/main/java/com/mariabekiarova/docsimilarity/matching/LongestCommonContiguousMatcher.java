package com.mariabekiarova.docsimilarity.matching;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class LongestCommonContiguousMatcher {
    private final AnalysisLimits limits;

    public LongestCommonContiguousMatcher() {
        this(AnalysisLimits.DEFAULT);
    }

    public LongestCommonContiguousMatcher(AnalysisLimits limits) {
        this.limits = Objects.requireNonNull(limits);
    }

    public Optional<Passage> find(List<String> a, List<String> b, int minimum) {
        if (minimum < 1) {
            throw new IllegalArgumentException("Minimum match length must be positive");
        }
        limits.checkSequences(a, b);
        boolean swapped = a.size() < b.size();
        var rows = swapped ? b : a;
        var columns = swapped ? a : b;
        if (minimum > columns.size()) {
            return Optional.empty();
        }

        int[] suffix = new int[columns.size()];
        int best = 0;
        int bestA = 0;
        int bestB = 0;
        int i = 0;
        for (String row : rows) {
            int diagonal = 0;
            int j = 0;
            for (String column : columns) {
                int above = suffix[j];
                int size = row.equals(column) ? diagonal + 1 : 0;
                suffix[j] = size;
                diagonal = above;
                if (size >= minimum && size >= best) {
                    int startA = (swapped ? j : i) + 1 - size;
                    int startB = (swapped ? i : j) + 1 - size;
                    if (size > best || startA < bestA || (startA == bestA && startB < bestB)) {
                        best = size;
                        bestA = startA;
                        bestB = startB;
                    }
                }
                j++;
            }
            i++;
        }
        return best == 0 ? Optional.empty()
                : Optional.of(new Passage(bestA, bestB, a.subList(bestA, bestA + best)));
    }
}
