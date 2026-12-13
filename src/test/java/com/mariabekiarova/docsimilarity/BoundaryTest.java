package com.mariabekiarova.docsimilarity;

import com.mariabekiarova.docsimilarity.config.BodyGuard;
import com.mariabekiarova.docsimilarity.dto.Requests;
import com.mariabekiarova.docsimilarity.dto.Responses;
import com.mariabekiarova.docsimilarity.matching.Passage;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.ComparisonResult;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.mariabekiarova.docsimilarity.similarity.Metric.LCS;
import static com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy.WORD;
import static org.junit.jupiter.api.Assertions.*;

class BoundaryTest {
    @Test
    void cellArithmeticRejectsOverflowBeforeMultiplicationOrAddition() {
        var limits = new AnalysisLimits(1, 1, 1, Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, limits.addCells(1, 2, Long.MAX_VALUE / 2));
        assertEquals(Long.MAX_VALUE, limits.addCells(Long.MAX_VALUE, 0, Long.MAX_VALUE));
        assertThrows(AnalysisLimits.Exceeded.class, () -> limits.addCells(2, 2, Long.MAX_VALUE / 2));
        assertThrows(AnalysisLimits.Exceeded.class, () -> limits.addCells(0, 2, Long.MAX_VALUE));
        assertThrows(AnalysisLimits.Exceeded.class, () -> limits.addCells(-1, 1, 1));
        assertThrows(AnalysisLimits.Exceeded.class, () -> limits.addCells(0, -1, 1));
        assertThrows(AnalysisLimits.Exceeded.class, () -> limits.addCells(0, 1, -1));
        assertThrows(AnalysisLimits.Exceeded.class, () -> AnalysisLimits.DEFAULT.addCells(Long.MAX_VALUE, 0, 0));
    }

    @Test
    void configurationMustAllowPositiveBudgetsAndOneExtraProbeByte() {
        assertThrows(IllegalArgumentException.class, () -> new AnalysisLimits(0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new AnalysisLimits(1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new AnalysisLimits(1, 1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new AnalysisLimits(1, 1, 1, 0));
        for (int bytes : new int[]{-1, 0, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> new BodyGuard(bytes, AnalysisLimits.DEFAULT));
        }
    }

    @Test
    void invalidResultCoordinatesAndIdentifiersAreRejected() {
        var result = new ComparisonResult(LCS, WORD, 1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new DocumentComparison(" ", "B", result));
        assertThrows(IllegalArgumentException.class, () -> new DocumentComparison("A", " ", result));
        assertThrows(IllegalArgumentException.class, () -> new DocumentComparison("A", "A", result));
        assertThrows(IllegalArgumentException.class, () -> new Passage(-1, 0, List.of("a")));
        assertThrows(IllegalArgumentException.class, () -> new Passage(0, -1, List.of("a")));
        assertThrows(IllegalArgumentException.class, () -> new Passage(0, 0, List.of()));
    }

    @Test
    void requestSnapshotsAreReadOnlyAndPreserveValidationInputs() {
        var input = new Requests.Input("A", "abc");
        var list = new ArrayList<>(List.of(input));
        list.add(null);
        var pairs = new Requests.Pairs(list, LCS, null, null, null, null);
        var ref = new Requests.Reference(input, list, LCS, null, null, null, null);
        list.clear();
        for (var copy : List.of(pairs.documents(), ref.candidates())) {
            assertEquals(input, copy.getFirst());
            assertNull(copy.get(1));
            assertThrows(UnsupportedOperationException.class, copy::clear);
        }
    }

    @Test
    void responseSnapshotsCannotBeChangedByCallers() {
        var tokens = new ArrayList<>(List.of("abc"));
        var match = new Responses.Match(0, 0, 1, tokens);
        var pairs = new ArrayList<>(List.of(new Responses.Pair("A", "B", 1, 1, 1)));
        var response = new Responses.Analysis(Responses.Mode.ALL_PAIRS, LCS, WORD, 1, 1, pairs);
        pairs.clear();
        tokens.clear();
        assertEquals(List.of("abc"), match.tokens());
        assertEquals("A", response.results().getFirst().idA());
        assertThrows(UnsupportedOperationException.class, match.tokens()::clear);
        assertThrows(UnsupportedOperationException.class, response.results()::clear);
    }

    @Test
    void stringRepresentationsProtectTextTokensAndIdentifiers() {
        String marker = "PRIVATE";
        var input = new Requests.Input(marker, marker);
        var passage = new Passage(0, 0, List.of(marker));
        var pair = new DocumentComparison(marker, "B", new ComparisonResult(LCS, WORD, 1, 1, 1));
        for (var value : List.of(input, input.document(), passage, pair, Responses.Pair.from(pair),
                new Responses.Search(true, Responses.Match.from(passage)),
                new Requests.Comparison(marker, marker, LCS, null, null, null),
                new Requests.Passage(marker, marker, 1, null, null, null),
                new Requests.Reference(input, List.of(input), LCS, null, null, null, null),
                new Requests.Pairs(List.of(input), LCS, null, null, null, null))) {
            assertFalse(value.toString().contains(marker), value.getClass().getName());
        }
    }
}
