package com.mariabekiarova.docsimilarity.model;

import java.util.List;
import java.util.Objects;

public record AnalysisLimits(int maxDocumentUnits, int maxDocuments, long maxBatchUnits, long maxCells) {
    public static final AnalysisLimits DEFAULT = new AnalysisLimits(100_000, 50, 1_000_000, 10_000_000);

    public AnalysisLimits {
        if (maxDocumentUnits < 1 || maxDocuments < 1 || maxBatchUnits < 1 || maxCells < 1) {
            throw new IllegalArgumentException("Analysis limits must be positive");
        }
    }

    public static final class Exceeded extends IllegalArgumentException {
        public Exceeded(String message) {
            super(message);
        }
    }

    public void checkDocument(String text) {
        if (text.length() > maxDocumentUnits) {
            throw new Exceeded("Document exceeds " + maxDocumentUnits + " UTF-16 units");
        }
    }

    public long addCells(long used, int n, long m) {
        if (used < 0 || used > maxCells || n < 0 || m < 0 || (n > 0 && m > (maxCells - used) / n)) {
            throw new Exceeded("Dynamic programming budget exceeded (" + maxCells + " cells)");
        }
        return used + n * m;
    }

    public void checkSequences(List<String> a, List<String> b) {
        Objects.requireNonNull(a, "first");
        Objects.requireNonNull(b, "second");
        addCells(0, a.size(), b.size());
        for (String token : a) {
            Objects.requireNonNull(token, "first token");
        }
        for (String token : b) {
            Objects.requireNonNull(token, "second token");
        }
    }
}
