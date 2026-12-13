package com.mariabekiarova.docsimilarity;

import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.io.PrintStream;
import java.util.Locale;

public final class Application {
    private Application() {}

    public static void main(String[] args) {
        printStatus(System.out);
    }

    static void printStatus(PrintStream output) {
        output.println("DocSimilarity Engine");
        var service = new ComparisonService();
        for (Metric metric : Metric.values()) {
            var result = service.compare("Silver, silver moon!", "Silver moon moon.",
                    TokenizationStrategy.WORD, TextProcessingOptions.DEFAULT, metric);
            output.printf(Locale.ROOT, "%s %s %.3f (%d and %d tokens)%n",
                    result.strategy(), result.metric(), result.score(),
                    result.tokenCountA(), result.tokenCountB());
        }
    }
}
