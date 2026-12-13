package com.mariabekiarova.docsimilarity.similarity;

import java.util.List;

public interface SimilarityMetric {
    double score(List<String> first, List<String> second);
}
