package com.mariabekiarova.docsimilarity.tokenizer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WordTokenizerTest {
    private final Tokenizer tokenizer = new WordTokenizer();

    @Test
    void preservesOrderAndRepetitionsAcrossSeparators() {
        assertEquals(List.of("Java", "Java", "Python", "SQL"),
                tokenizer.tokenize("...Java\t  Java\nPython,SQL!"));
    }

    @Test
    void splitsPunctuationAndKeepsAlphanumericWords() {
        assertEquals(List.of("well", "read", "can", "t", "3", "14", "v2", "٣"),
                tokenizer.tokenize("well-read can't 3.14 v2_٣"));
    }

    @Test
    void keepsAttachedMarksAndIgnoresLeadingMarks() {
        assertEquals(List.of("Програмиране", "на", "Java", "e\u0301"),
                tokenizer.tokenize("\u0301Програмиране на Java e\u0301"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?!,."})
    void noWords(String text) {
        assertTrue(tokenizer.tokenize(text).isEmpty());
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> tokenizer.tokenize(null));
    }
}
