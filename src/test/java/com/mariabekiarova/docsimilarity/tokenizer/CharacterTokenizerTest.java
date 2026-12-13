package com.mariabekiarova.docsimilarity.tokenizer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CharacterTokenizerTest {
    private final Tokenizer tokenizer = new CharacterTokenizer();

    @Test
    void usesCodePointsIncludingWhitespaceAndMarks() {
        assertEquals(List.of("A", "😀", "B", " ", "Я", "!", "!", "e", "\u0301"),
                tokenizer.tokenize("A😀B Я!!e\u0301"));
    }

    @Test
    void emptyHasNoCodePoints() {
        assertTrue(tokenizer.tokenize("").isEmpty());
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> tokenizer.tokenize(null));
    }
}
