package com.mariabekiarova.docsimilarity.normalization;

import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class TextNormalizerTest {
    private final TextNormalizer normalizer = new TextNormalizer();

    @ParameterizedTest
    @CsvSource({"'   Hello,   WORLD!  ', 'hello, world!'", "'Cafe\u0301', café", "'',''", "'  ',''"})
    void defaults(String text, String expected) {
        assertEquals(expected, normalizer.normalize(text, TextProcessingOptions.DEFAULT));
    }

    @Test
    void whitespaceAndCaseAreIndependent() {
        String text = "\tOne\u00a0\u2003Two\n\r ";
        assertEquals("One Two", normalizer.normalize(text, new TextProcessingOptions(true, true)));
        assertEquals("\tone\u00a0\u2003two\n\r ",
                normalizer.normalize(text, new TextProcessingOptions(false, false)));
    }

    @Test
    @ResourceLock(Resources.LOCALE)
    void lowercaseDoesNotDependOnTurkishDefaultLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"));
            assertEquals("i", normalizer.normalize("I", TextProcessingOptions.DEFAULT));
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void rejectsMissingArguments() {
        assertThrows(NullPointerException.class, () -> normalizer.normalize(null, TextProcessingOptions.DEFAULT));
        assertThrows(NullPointerException.class, () -> normalizer.normalize("", null));
    }
}
