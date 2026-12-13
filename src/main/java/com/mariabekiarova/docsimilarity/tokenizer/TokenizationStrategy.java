package com.mariabekiarova.docsimilarity.tokenizer;

public enum TokenizationStrategy {
    WORD(new WordTokenizer()),
    CHARACTER(new CharacterTokenizer());

    private final Tokenizer tokenizer;

    TokenizationStrategy(Tokenizer tokenizer) {
        this.tokenizer = tokenizer;
    }

    public Tokenizer tokenizer() {
        return tokenizer;
    }
}
