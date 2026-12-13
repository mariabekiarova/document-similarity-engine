package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.Document;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.mariabekiarova.docsimilarity.model.TextProcessingOptions.DEFAULT;
import static com.mariabekiarova.docsimilarity.similarity.Metric.JACCARD;
import static com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy.WORD;
import static org.junit.jupiter.api.Assertions.*;

class RankingTest {
    private final DocumentAnalysisService service = new DocumentAnalysisService();

    @Test
    void ranksByScoreThenCandidateIdWithoutModifyingInput() {
        var candidates = List.of(new Document("C", "x"), new Document("B", "x"), new Document("A", "z"));
        var pairs = service.against(new Document("R", "x"), candidates, WORD, DEFAULT, JACCARD);
        var input = new ArrayList<>(pairs.reversed());
        assertEquals(List.of(pairs.get(1), pairs.get(2)), Ranking.rank(input, 2));
        assertEquals(pairs.reversed(), input);
        assertEquals(Ranking.rank(input), Ranking.rank(input, 10));
        assertThrows(UnsupportedOperationException.class, () -> Ranking.rank(input).clear());
    }

    @Test
    void tiesUseBothCanonicalIds() {
        var docs = List.of(new Document("C", "x"), new Document("A", "x"), new Document("B", "x"));
        var pairs = service.allPairs(docs, WORD, DEFAULT, JACCARD);
        assertEquals(pairs, Ranking.rank(pairs.reversed()));
    }

    @Test
    void emptyAndInvalidLimits() {
        assertTrue(Ranking.rank(List.of()).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> Ranking.rank(List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> Ranking.rank(List.of(), -1));
    }
}
