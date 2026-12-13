package com.mariabekiarova.docsimilarity.service;

import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.Document;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class DocumentAnalysisService {
    private record Prepared(String id, List<String> tokens) {}

    private final AnalysisLimits limits;
    private final TextPreprocessor preprocessing;
    private final ComparisonService comparisons;

    public DocumentAnalysisService() {
        this(AnalysisLimits.DEFAULT);
    }

    public DocumentAnalysisService(AnalysisLimits limits) {
        this(limits, new TextPreprocessor());
    }

    DocumentAnalysisService(AnalysisLimits limits, TextPreprocessor preprocessing) {
        this.limits = Objects.requireNonNull(limits);
        this.preprocessing = Objects.requireNonNull(preprocessing);
        comparisons = new ComparisonService(limits);
    }

    public List<DocumentComparison> against(Document reference, Collection<Document> candidates,
                                            TokenizationStrategy strategy, TextProcessingOptions options,
                                            Metric metric) {
        Objects.requireNonNull(reference, "reference");
        checkCount(1L + candidates.size());
        var documents = new ArrayList<Document>();
        documents.add(reference);
        documents.addAll(candidates);
        return analyze(documents, true, strategy, options, metric);
    }

    public List<DocumentComparison> allPairs(Collection<Document> documents, TokenizationStrategy strategy,
                                             TextProcessingOptions options, Metric metric) {
        checkCount(documents.size());
        return analyze(new ArrayList<>(documents), false, strategy, options, metric);
    }

    public static final class DuplicateId extends IllegalArgumentException {
        public DuplicateId() {
            super("Duplicate document identifier");
        }
    }

    private void checkCount(long count) {
        if (count > limits.maxDocuments()) {
            throw new AnalysisLimits.Exceeded("Batch exceeds " + limits.maxDocuments() + " documents");
        }
    }

    private List<DocumentComparison> analyze(List<Document> documents, boolean referenceMode,
                                              TokenizationStrategy strategy, TextProcessingOptions options,
                                              Metric metric) {
        Objects.requireNonNull(strategy, "strategy");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(metric, "metric");
        var ids = new HashSet<String>();
        long units = 0;
        for (Document document : documents) {
            Objects.requireNonNull(document, "document");
            if (!ids.add(document.id())) {
                throw new DuplicateId();
            }
            limits.checkDocument(document.content());
            units += document.content().length();
            if (units > limits.maxBatchUnits()) {
                throw new AnalysisLimits.Exceeded("Batch exceeds " + limits.maxBatchUnits() + " UTF-16 units");
            }
        }
        if (documents.size() < 2) {
            return List.of();
        }
        documents.subList(referenceMode ? 1 : 0, documents.size()).sort(Comparator.comparing(Document::id));
        var prepared = documents.stream().map(doc -> new Prepared(doc.id(),
                preprocessing.prepare(doc.content(), strategy, options))).toList();

        int sources = referenceMode ? 1 : prepared.size() - 1;
        if (metric == Metric.LCS) {
            // Sum n_i * (n_{i+1} + ... + n_last) before computing any score.
            long remaining = prepared.stream().mapToLong(doc -> doc.tokens().size()).sum();
            long used = 0;
            for (int i = 0; i < sources; i++) {
                int count = prepared.get(i).tokens().size();
                remaining -= count;
                used = limits.addCells(used, count, remaining);
            }
        }

        var results = new ArrayList<DocumentComparison>();
        for (int i = 0; i < sources; i++) {
            var a = prepared.get(i);
            for (int j = i + 1; j < prepared.size(); j++) {
                var b = prepared.get(j);
                results.add(new DocumentComparison(a.id(), b.id(),
                        comparisons.compareTokens(a.tokens(), b.tokens(), strategy, metric)));
            }
        }
        return List.copyOf(results);
    }
}
