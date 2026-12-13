package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.Document;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.mariabekiarova.docsimilarity.model.TextProcessingOptions.DEFAULT;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import static com.mariabekiarova.docsimilarity.similarity.Metric.*;
import static com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy.*;
import static org.junit.jupiter.api.Assertions.*;

class DocumentAnalysisServiceTest {
    private final DocumentAnalysisService service = new DocumentAnalysisService();
    private final Document a = new Document("A", "red blue");
    private final Document b = new Document("B", "blue red");
    private final Document c = new Document("C", "red gold");
    private final Document d = new Document("D", "");

    @ParameterizedTest
    @EnumSource(Metric.class)
    void referenceIsFirstEvenWhenItsIdSortsLast(Metric metric) {
        var results = service.against(b, List.of(d, a), WORD, DEFAULT, metric);
        assertEquals(List.of("BA", "BD"), ids(results));
        var result = results.getFirst().result();
        assertEquals(metric, result.metric());
        assertEquals(WORD, result.strategy());
        assertEquals(metric == LCS ? 0.5 : 1, result.score(), 1e-12);
        assertEquals(2, result.tokenCountA());
        assertEquals(0, results.getLast().result().tokenCountB());
        assertEquals(0, results.getLast().result().score());
        assertThrows(UnsupportedOperationException.class, results::clear);
    }

    @Test
    void canonicalPairsAndExactlyOneTokenizationPerDocument() {
        var calls = new AtomicInteger();
        var counting = new TextPreprocessor(strategy -> text -> {
            calls.incrementAndGet();
            return strategy.tokenizer().tokenize(text);
        });
        var analysis = new DocumentAnalysisService(AnalysisLimits.DEFAULT, counting);
        var documents = List.of(d, c, a, b);
        var pairs = analysis.allPairs(documents, WORD, DEFAULT, JACCARD);
        assertEquals(List.of("AB", "AC", "AD", "BC", "BD", "CD"), ids(pairs));
        assertEquals(4, calls.get());
        assertEquals(pairs, service.allPairs(documents.reversed(), WORD, DEFAULT, JACCARD));
        analysis.against(a, List.of(c, d, b), WORD, DEFAULT, COSINE);
        assertEquals(8, calls.get());
    }

    private List<String> ids(List<DocumentComparison> pairs) {
        return pairs.stream().map(p -> p.idA() + p.idB()).toList();
    }

    @Test
    void configurationIsLocalToEachRequest() {
        var docs = List.of(new Document("1", "A "), new Document("2", "a"));
        var strict = new TextProcessingOptions(true, false);
        var pair = service.allPairs(docs, CHARACTER, strict, LCS).getFirst().result();
        assertEquals(2, pair.tokenCountA());
        assertEquals(0, pair.score());
        assertEquals(1, service.allPairs(docs, CHARACTER, DEFAULT, LCS).getFirst().result().score());
    }

    @Test
    void insufficientDocumentsYieldNoPairs() {
        assertTrue(service.allPairs(List.of(), WORD, DEFAULT, LCS).isEmpty());
        assertTrue(service.allPairs(List.of(a), WORD, DEFAULT, LCS).isEmpty());
        assertTrue(service.against(b, List.of(), WORD, DEFAULT, LCS).isEmpty());
    }

    @Test
    void validatesDocumentsAndConfigurationBeforeEarlyReturn() {
        assertThrows(NullPointerException.class, () -> new Document(null, ""));
        assertThrows(NullPointerException.class, () -> new Document("A", null));
        assertThrows(IllegalArgumentException.class, () -> new Document("  ", ""));
        var duplicate = new Document("A", "other");
        assertThrows(IllegalArgumentException.class, () -> service.against(a, List.of(duplicate), WORD, DEFAULT, LCS));
        assertThrows(IllegalArgumentException.class, () -> service.allPairs(List.of(a, duplicate), WORD, DEFAULT, LCS));
        assertThrows(NullPointerException.class, () -> service.against(null, List.of(), WORD, DEFAULT, LCS));
        assertThrows(NullPointerException.class, () -> service.allPairs(null, WORD, DEFAULT, LCS));
        assertThrows(NullPointerException.class, () -> service.allPairs(Arrays.asList(a, null), WORD, DEFAULT, LCS));
        assertThrows(NullPointerException.class, () -> service.allPairs(List.of(), null, DEFAULT, LCS));
        assertThrows(NullPointerException.class, () -> service.allPairs(List.of(), WORD, null, LCS));
        assertThrows(NullPointerException.class, () -> service.allPairs(List.of(), WORD, DEFAULT, null));
    }

    @Test
    void aggregateCostIncludesEverySelectedPairAndAllowsExactLimit() {
        var limited = new DocumentAnalysisService(new AnalysisLimits(20, 4, 80, 8));
        assertEquals(2, limited.against(a, List.of(b, c), WORD, DEFAULT, LCS).size());
        var docs = List.of(a, b, c);
        assertThrows(IllegalArgumentException.class, () -> limited.allPairs(docs, WORD, DEFAULT, LCS));
        assertThrows(IllegalArgumentException.class, () -> limited.against(a,
                List.of(b, c, new Document("E", "red")), WORD, DEFAULT, LCS));
        assertEquals(3, limited.allPairs(docs, WORD, DEFAULT, COSINE).size());
    }

    @Test
    void enforcesDocumentCountBatchUnitsAndRawUtf16Limits() {
        var limits = new AnalysisLimits(8, 2, 15, 20);
        var limited = new DocumentAnalysisService(limits);
        assertThrows(IllegalArgumentException.class, () -> limited.against(a, List.of(b, c), WORD, DEFAULT, COSINE));
        assertThrows(IllegalArgumentException.class, () -> limited.allPairs(List.of(a, b), WORD, DEFAULT, JACCARD));
        var large = "😀".repeat(5);
        assertThrows(IllegalArgumentException.class, () -> limited.allPairs(
                List.of(new Document("x", large)), WORD, DEFAULT, JACCARD));
        var single = new ComparisonService(limits);
        assertThrows(IllegalArgumentException.class, () -> single.compare(large, "", WORD, DEFAULT, LCS));
        assertThrows(IllegalArgumentException.class, () -> single.longestPassage("", large, WORD, DEFAULT, 1));
        assertEquals(1, single.compare(large, large, CHARACTER, DEFAULT, JACCARD).score());
        assertThrows(IllegalArgumentException.class, () -> new AnalysisLimits(0, 1, 1, 1));
        var max = new AnalysisLimits(1, 1, 1, Long.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> max.addCells(1, 2, Long.MAX_VALUE));
    }
}
