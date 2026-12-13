package com.mariabekiarova.docsimilarity.tokenizer;

import java.util.List;
import java.util.Objects;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public final class WordTokenizer implements Tokenizer {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{Nd}][\\p{L}\\p{Nd}\\p{M}]*");

    @Override
    public List<String> tokenize(String normalizedText) {
        return WORD.matcher(Objects.requireNonNull(normalizedText, "normalizedText"))
                .results().map(MatchResult::group).toList();
    }
}
