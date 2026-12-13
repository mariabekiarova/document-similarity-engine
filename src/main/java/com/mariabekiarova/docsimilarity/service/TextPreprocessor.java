package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.normalization.TextNormalizer;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;
import com.mariabekiarova.docsimilarity.tokenizer.Tokenizer;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

final class TextPreprocessor {
    private final TextNormalizer normalizer = new TextNormalizer();
    private final Function<TokenizationStrategy, Tokenizer> select;

    TextPreprocessor() {
        this(TokenizationStrategy::tokenizer);
    }

    TextPreprocessor(Function<TokenizationStrategy, Tokenizer> select) {
        this.select = Objects.requireNonNull(select);
    }

    List<String> prepare(String text, TokenizationStrategy strategy, TextProcessingOptions options) {
        return select.apply(strategy).tokenize(normalizer.normalize(text, options));
    }
}
