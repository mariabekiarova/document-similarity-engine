package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.ComparisonResult;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import org.junit.jupiter.api.Test;

import static com.mariabekiarova.docsimilarity.model.TextProcessingOptions.DEFAULT;
import static com.mariabekiarova.docsimilarity.similarity.Metric.*;
import static com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy.*;
import static org.junit.jupiter.api.Assertions.*;

class ComparisonServiceTest {
    private final ComparisonService service = new ComparisonService();

    @Test
    void wordCountsIncludeDuplicatesAndCanonicalFormsMatch() {
        var result = service.compare("Café, CAFÉ", "cafe\u0301 tea milk", WORD, DEFAULT, JACCARD);
        assertEquals(new ComparisonResult(JACCARD, WORD, 1.0 / 3, 2, 3), result);
    }

    @Test
    void cosineUsesWordFrequencies() {
        var result = service.compare("red red blue", "red", WORD, DEFAULT, COSINE);
        assertEquals(2 / Math.sqrt(5), result.score(), 1e-12);
        assertEquals(COSINE, result.metric());
    }

    @Test
    void characterComparisonRespectsWhitespaceOptions() {
        var result = service.compare("😀 ", "😀!", CHARACTER, new TextProcessingOptions(true, false), JACCARD);
        assertEquals(new ComparisonResult(JACCARD, CHARACTER, 1.0 / 3, 2, 2), result);
    }

    @Test
    void consecutiveRequestsDoNotShareConfigurationOrCounts() {
        var before = service.compare("JAVA", "java", WORD, DEFAULT, JACCARD);
        assertEquals(1.0, before.score());
        assertEquals(0.0, service.compare("JAVA", "java", CHARACTER,
                new TextProcessingOptions(true, true), COSINE).score());
        assertEquals(before, service.compare("JAVA", "java", WORD, DEFAULT, JACCARD));
    }

    @Test
    void insufficientContentAfterTokenization() {
        assertEquals(new ComparisonResult(COSINE, WORD, 0, 0, 0),
                service.compare("", "!!!", WORD, DEFAULT, COSINE));
    }

    @Test
    void rejectsMissingInputsAndConfiguration() {
        assertThrows(NullPointerException.class, () -> service.compare(null, "", WORD, DEFAULT, COSINE));
        assertThrows(NullPointerException.class, () -> service.compare("", null, WORD, DEFAULT, COSINE));
        assertThrows(NullPointerException.class, () -> service.compare("", "", null, DEFAULT, COSINE));
        assertThrows(NullPointerException.class, () -> service.compare("", "", WORD, null, COSINE));
        assertThrows(NullPointerException.class, () -> service.compare("", "", WORD, DEFAULT, null));
    }
}
