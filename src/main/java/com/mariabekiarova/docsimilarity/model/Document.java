package com.mariabekiarova.docsimilarity.model;

import java.util.Objects;

public record Document(String id, String content) {
    public Document {
        if (Objects.requireNonNull(id, "id").isBlank()) {
            throw new IllegalArgumentException("Blank document identifier");
        }
        Objects.requireNonNull(content, "content");
    }
}
