package com.mariabekiarova.docsimilarity.similarity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CosineSimilarity implements SimilarityMetric {
    @Override
    public double score(List<String> first, List<String> second) {
        var a = frequencies(first);
        var b = frequencies(second);
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        double dot = 0.0;
        for (var entry : a.entrySet()) {
            dot += entry.getValue().doubleValue() * b.getOrDefault(entry.getKey(), 0);
        }
        // Roundoff can push proportional vectors just above one.
        return Math.min(1.0, dot / (norm(a) * norm(b)));
    }

    private static Map<String, Integer> frequencies(List<String> tokens) {
        Map<String, Integer> counts = new HashMap<>();
        for (String token : Objects.requireNonNull(tokens, "tokens")) {
            counts.merge(Objects.requireNonNull(token, "token"), 1, Integer::sum);
        }
        return counts;
    }

    private static double norm(Map<String, Integer> counts) {
        double squared = 0.0;
        for (double count : counts.values()) {
            squared += count * count;
        }
        return Math.sqrt(squared);
    }
}
