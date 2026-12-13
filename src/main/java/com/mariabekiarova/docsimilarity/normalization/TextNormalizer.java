package com.mariabekiarova.docsimilarity.normalization;

import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class TextNormalizer {
    private static final Pattern WHITESPACE = Pattern.compile("\\p{IsWhite_Space}+");

    public String normalize(String text, TextProcessingOptions options) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(options, "options");
        String result = Normalizer.normalize(text, Normalizer.Form.NFC);
        if (!options.caseSensitive()) {
            result = Normalizer.normalize(result.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
        }
        if (options.normalizeWhitespace()) {
            result = WHITESPACE.matcher(result).replaceAll(" ");
            int start = result.startsWith(" ") ? 1 : 0;
            int end = result.endsWith(" ") ? result.length() - 1 : result.length();
            result = result.substring(start, Math.max(start, end));
        }
        return result;
    }
}
