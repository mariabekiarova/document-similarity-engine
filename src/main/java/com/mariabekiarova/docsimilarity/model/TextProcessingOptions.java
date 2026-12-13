package com.mariabekiarova.docsimilarity.model;

public record TextProcessingOptions(boolean caseSensitive, boolean normalizeWhitespace) {
    public static final TextProcessingOptions DEFAULT = new TextProcessingOptions(false, true);
}
