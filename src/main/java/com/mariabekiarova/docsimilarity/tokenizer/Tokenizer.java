package com.mariabekiarova.docsimilarity.tokenizer;

import java.util.List;

public interface Tokenizer {
    List<String> tokenize(String normalizedText);
}
