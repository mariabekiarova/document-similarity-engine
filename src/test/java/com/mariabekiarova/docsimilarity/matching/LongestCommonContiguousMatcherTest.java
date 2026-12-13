package com.mariabekiarova.docsimilarity.matching;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.similarity.LcsSimilarity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LongestCommonContiguousMatcherTest {
    private final LongestCommonContiguousMatcher matcher = new LongestCommonContiguousMatcher();

    @Test
    void middlePositionsSurviveAxisSwap() {
        var a = List.of("a", "java", "python", "b");
        var b = List.of("x", "y", "java", "python", "z");
        assertEquals(new Passage(1, 2, List.of("java", "python")), matcher.find(a, b, 2).orElseThrow());
        assertEquals(new Passage(2, 1, List.of("java", "python")), matcher.find(b, a, 1).orElseThrow());
    }

    @Test
    void breaksTiesByOriginalAThenOriginalB() {
        var a = List.of("x", "y", "a", "b");
        var b = List.of("a", "b", "x", "y", "x", "y");
        assertEquals(new Passage(0, 2, List.of("x", "y")), matcher.find(a, b, 1).orElseThrow());
    }

    @Test
    void gapsResetContiguousLength() {
        var a = List.of("a", "b", "c");
        var b = List.of("a", "x", "b", "y", "c");
        assertEquals(0.75, new LcsSimilarity().score(a, b));
        assertTrue(matcher.find(a, b, 2).isEmpty());
        assertEquals(1, matcher.find(a, b, 1).orElseThrow().length());
    }

    @Test
    void repeatedIdenticalPassageIsDetachedFromInput() {
        var tokens = new ArrayList<>(List.of("x", "x", "y"));
        var result = matcher.find(tokens, tokens, 3).orElseThrow();
        tokens.clear();
        assertEquals(new Passage(0, 0, List.of("x", "x", "y")), result);
        assertThrows(UnsupportedOperationException.class, () -> result.tokens().clear());
    }

    @Test
    void noQualifyingMatch() {
        var a = List.of("a");
        assertEquals(Optional.empty(), matcher.find(a, List.of("b"), 1));
        assertTrue(matcher.find(a, List.of(), 1).isEmpty());
        assertTrue(matcher.find(List.of(), List.of(), 1).isEmpty());
        assertTrue(matcher.find(a, a, 2).isEmpty());
    }

    @Test
    void validatesInputsAndDirectBudget() {
        var a = List.of("a", "b");
        assertThrows(IllegalArgumentException.class, () -> matcher.find(a, a, 0));
        assertThrows(NullPointerException.class, () -> matcher.find(null, a, 1));
        assertThrows(NullPointerException.class, () -> matcher.find(a, null, 1));
        assertThrows(NullPointerException.class, () -> matcher.find(a, Arrays.asList("x", null), 1));
        var limited = new LongestCommonContiguousMatcher(new AnalysisLimits(10, 2, 20, 3));
        assertThrows(IllegalArgumentException.class, () -> limited.find(a, a, 1));
        assertThrows(IllegalArgumentException.class, () -> new Passage(-1, 0, a));
        assertThrows(IllegalArgumentException.class, () -> new Passage(0, 0, List.of()));
    }
}
