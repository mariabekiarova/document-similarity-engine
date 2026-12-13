package com.mariabekiarova.docsimilarity.dto;

import com.mariabekiarova.docsimilarity.matching.Passage;
import com.mariabekiarova.docsimilarity.model.ComparisonResult;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public final class Responses {
    private Responses() {}

    @Schema(name = "ComparisonResponse")
    public record Comparison(Metric metric, TokenizationStrategy strategy, double score,
                             int tokenCountA, int tokenCountB) {
        public static Comparison from(ComparisonResult r) {
            return new Comparison(r.metric(), r.strategy(), r.score(), r.tokenCountA(), r.tokenCountB());
        }
    }

    @Schema(name = "MatchResponse")
    public record Match(int startTokenA, int startTokenB, int length, List<String> tokens) {
        public Match {
            tokens = List.copyOf(tokens);
        }

        public static Match from(Passage p) {
            return new Match(p.startTokenA(), p.startTokenB(), p.length(), p.tokens());
        }

        @Override public String toString() { return "Match[redacted]"; }
    }

    @Schema(name = "SearchResponse")
    public record Search(boolean found, Match passage) {}

    @Schema(name = "PairResponse")
    public record Pair(String idA, String idB, double score, int tokenCountA, int tokenCountB) {
        public static Pair from(DocumentComparison pair) {
            var r = pair.result();
            return new Pair(pair.idA(), pair.idB(), r.score(), r.tokenCountA(), r.tokenCountB());
        }

        @Override public String toString() { return "Pair[redacted]"; }
    }

    public enum Mode { REFERENCE, ALL_PAIRS }

    @Schema(name = "AnalysisResponse")
    public record Analysis(Mode mode, Metric metric, TokenizationStrategy strategy, int totalComparisons,
                           int returnedResults, List<Pair> results) {
        public Analysis {
            results = List.copyOf(results);
        }
    }

    @Schema(name = "HealthResponse")
    public record Health(String status, String application) {}

    @Schema(name = "MetricInfoResponse")
    public record MetricInfo(Metric id, String name, String description, boolean orderMatters,
                             boolean repetitionsMatter, int minimum, int maximum, String complexity) {
        public static MetricInfo from(Metric metric) {
            return switch (metric) {
                case JACCARD -> new MetricInfo(metric, "Jaccard", "Unique intersection divided by union",
                        false, false, 0, 1, "Expected O(n + m)");
                case COSINE -> new MetricInfo(metric, "Cosine", "Cosine of raw token frequency vectors",
                        false, true, 0, 1, "Expected O(n + m)");
                case LCS -> new MetricInfo(metric, "Longest common subsequence",
                        "Twice the ordered subsequence length divided by total token count",
                        true, true, 0, 1, "O(n * m) cells, O(min(n, m)) working space");
            };
        }
    }
}
