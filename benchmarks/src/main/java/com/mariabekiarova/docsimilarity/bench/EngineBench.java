package com.mariabekiarova.docsimilarity.bench;

import com.mariabekiarova.docsimilarity.matching.LongestCommonContiguousMatcher;
import com.mariabekiarova.docsimilarity.matching.Passage;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.Document;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import com.mariabekiarova.docsimilarity.normalization.TextNormalizer;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import com.mariabekiarova.docsimilarity.similarity.CosineSimilarity;
import com.mariabekiarova.docsimilarity.similarity.JaccardSimilarity;
import com.mariabekiarova.docsimilarity.similarity.LcsSimilarity;
import com.mariabekiarova.docsimilarity.tokenizer.CharacterTokenizer;
import com.mariabekiarova.docsimilarity.tokenizer.WordTokenizer;
import org.openjdk.jmh.annotations.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static com.mariabekiarova.docsimilarity.model.TextProcessingOptions.DEFAULT;
import static com.mariabekiarova.docsimilarity.similarity.Metric.JACCARD;
import static com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy.WORD;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Threads(1)
@Warmup(iterations = 3, time = 250, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 5, time = 250, timeUnit = TimeUnit.MILLISECONDS)
@Fork(value = 2, jvmArgs = {"-Xms256m", "-Xmx256m", "-XX:+UseG1GC"})
public class EngineBench {
    // Every term occurs twice. Half the vocabulary belongs to all documents.
    private static List<String> tokens(int n, int doc) {
        var words = new ArrayList<String>(n);
        for (int i = 0; i < n; i++) {
            int term = i % (n / 2);
            words.add("w" + (100000 + (term < n / 4 ? 0 : doc * 1000) + term));
        }
        Collections.shuffle(words, new Random(8100L + doc));
        return List.copyOf(words);
    }

    @State(Scope.Thread)
    public static class Pair {
        @Param({"128", "256", "512", "1024", "2048"})
        public int n;
        List<String> a;
        List<String> b;
        final JaccardSimilarity jaccard = new JaccardSimilarity();
        final CosineSimilarity cosine = new CosineSimilarity();
        final LcsSimilarity lcs = new LcsSimilarity();
        final LongestCommonContiguousMatcher matcher = new LongestCommonContiguousMatcher();

        @Setup
        public void prepare() {
            a = tokens(n, 0);
            b = tokens(n, 1);
            AnalysisLimits.DEFAULT.checkSequences(a, b);
            if (jaccard.score(a, b) != 1.0 / 3 || Math.abs(cosine.score(a, b) - 0.5) > 1e-12) {
                throw new IllegalStateException("Unexpected vocabulary overlap");
            }
        }
    }

    @Benchmark public double jaccard(Pair p) { return p.jaccard.score(p.a, p.b); }
    @Benchmark public double cosine(Pair p) { return p.cosine.score(p.a, p.b); }
    @Benchmark public double lcs(Pair p) { return p.lcs.score(p.a, p.b); }
    @Benchmark public Optional<Passage> contiguous(Pair p) { return p.matcher.find(p.a, p.b, 1); }

    @State(Scope.Thread)
    public static class Text {
        @Param({"ascii", "unicode"})
        public String corpus;
        String raw;
        String normalized;
        final TextNormalizer normalizer = new TextNormalizer();
        final WordTokenizer words = new WordTokenizer();
        final CharacterTokenizer characters = new CharacterTokenizer();

        @Setup
        public void prepare() {
            raw = (corpus.equals("ascii") ? "  Blue\tMOON, Cafe! 42\n" : "  Синя\tЛУНА, Cafe\u0301! 42😀\n").repeat(128);
            normalized = normalizer.normalize(raw, DEFAULT);
        }
    }

    @Benchmark public String normalize(Text t) { return t.normalizer.normalize(t.raw, DEFAULT); }
    @Benchmark public List<String> words(Text t) { return t.words.tokenize(t.normalized); }
    @Benchmark public List<String> characters(Text t) { return t.characters.tokenize(t.normalized); }

    @State(Scope.Thread)
    public static class Batch {
        @Param({"5", "10", "20", "50"})
        public int d;
        List<Document> documents;
        List<Document> candidates;
        final DocumentAnalysisService service = new DocumentAnalysisService();

        @Setup
        public void prepare() {
            documents = IntStream.range(0, d)
                    .mapToObj(i -> new Document("d" + i, String.join(" ", tokens(128, i)))).toList();
            candidates = documents.subList(1, d);
        }
    }

    @Benchmark
    public List<DocumentComparison> reference(Batch batch) {
        return batch.service.against(batch.documents.getFirst(), batch.candidates, WORD, DEFAULT, JACCARD);
    }

    @Benchmark
    public List<DocumentComparison> allPairs(Batch batch) {
        return batch.service.allPairs(batch.documents, WORD, DEFAULT, JACCARD);
    }
}
