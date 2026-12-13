package com.mariabekiarova.docsimilarity.similarity;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class JaccardSimilarity implements SimilarityMetric {
    @Override
    public double score(List<String> first, List<String> second) {
        Set<String> a = unique(first);
        Set<String> b = unique(second);
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        Set<String> smaller = a.size() <= b.size() ? a : b;
        Set<String> larger = smaller == a ? b : a;
        long intersection = smaller.stream().filter(larger::contains).count();
        long union = (long) a.size() + b.size() - intersection;
        return (double) intersection / union;
    }

    private static Set<String> unique(List<String> tokens) {
        Set<String> values = new HashSet<>();
        for (String token : Objects.requireNonNull(tokens, "tokens")) {
            values.add(Objects.requireNonNull(token, "token"));
        }
        return values;
    }
}
