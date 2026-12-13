package com.mariabekiarova.docsimilarity.matching;

import java.util.List;

public record Passage(int startTokenA, int startTokenB, List<String> tokens) {
    @Override
    public String toString() {
        return "Passage[redacted]";
    }

    public Passage {
        tokens = List.copyOf(tokens);
        if (startTokenA < 0 || startTokenB < 0 || tokens.isEmpty()) {
            throw new IllegalArgumentException("A passage needs nonnegative positions and at least one token");
        }
    }

    public int length() {
        return tokens.size();
    }
}
