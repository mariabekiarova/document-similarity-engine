package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.DocumentComparison;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class Ranking {
    private static final Comparator<DocumentComparison> ORDER = Comparator
            .comparingDouble((DocumentComparison pair) -> pair.result().score()).reversed()
            .thenComparing(DocumentComparison::idA)
            .thenComparing(DocumentComparison::idB);

    private Ranking() {}

    public static List<DocumentComparison> rank(Collection<DocumentComparison> results) {
        return rank(results, Integer.MAX_VALUE);
    }

    public static List<DocumentComparison> rank(Collection<DocumentComparison> results, int topK) {
        if (topK < 1) {
            throw new IllegalArgumentException("Top K must be positive");
        }
        return results.stream().sorted(ORDER).limit(topK).toList();
    }
}
