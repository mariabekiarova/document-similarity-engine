package com.mariabekiarova.docsimilarity;

import com.mariabekiarova.docsimilarity.model.Document;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import com.mariabekiarova.docsimilarity.service.Ranking;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

public final class Application {
    private Application() {}

    public static void main(String[] args) {
        printStatus(System.out);
    }

    static void printStatus(PrintStream output) {
        output.println("DocSimilarity Engine");
        var service = new ComparisonService();
        var a = new Document("A", "Silver, silver moon!");
        var b = new Document("B", "Silver moon moon.");
        var words = TokenizationStrategy.WORD;
        var options = TextProcessingOptions.DEFAULT;
        for (Metric metric : Metric.values()) {
            var result = service.compare(a.content(), b.content(), words, options, metric);
            output.printf(Locale.ROOT, "%s %s %.3f (%d and %d tokens)%n",
                    result.strategy(), result.metric(), result.score(),
                    result.tokenCountA(), result.tokenCountB());
        }
        var match = service.longestPassage(a.content(), b.content(), words, options, 2).orElseThrow();
        output.printf("Passage A[%d] B[%d] %s%n", match.startTokenA(), match.startTokenB(), match.tokens());
        var candidates = List.of(b, new Document("C", "Bright stars"), new Document("D", a.content()));
        var results = new DocumentAnalysisService().against(a, candidates, words, options, Metric.LCS);
        for (var pair : Ranking.rank(results)) {
            output.printf(Locale.ROOT, "LCS %s-%s %.3f%n", pair.idA(), pair.idB(), pair.result().score());
        }
    }
}
