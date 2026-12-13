package com.mariabekiarova.docsimilarity.similarity;

public enum Metric {
    JACCARD(new JaccardSimilarity()),
    COSINE(new CosineSimilarity());

    private final SimilarityMetric implementation;

    Metric(SimilarityMetric implementation) {
        this.implementation = implementation;
    }

    public SimilarityMetric implementation() {
        return implementation;
    }
}
