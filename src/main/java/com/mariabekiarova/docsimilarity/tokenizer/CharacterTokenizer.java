package com.mariabekiarova.docsimilarity.tokenizer;

import java.util.List;
import java.util.Objects;

public final class CharacterTokenizer implements Tokenizer {
    @Override
    public List<String> tokenize(String normalizedText) {
        return Objects.requireNonNull(normalizedText, "normalizedText")
                .codePoints().mapToObj(Character::toString).toList();
    }
}
