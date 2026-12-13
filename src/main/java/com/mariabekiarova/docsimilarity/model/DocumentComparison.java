package com.mariabekiarova.docsimilarity.model;

import java.util.Objects;

public record DocumentComparison(String idA, String idB, ComparisonResult result) {
    @Override public String toString() { return "DocumentComparison[redacted]"; }

    public DocumentComparison {
        Objects.requireNonNull(result, "result");
        if (idA.isBlank() || idB.isBlank() || idA.equals(idB)) {
            throw new IllegalArgumentException("Expected two distinct nonblank identifiers");
        }
    }
}
