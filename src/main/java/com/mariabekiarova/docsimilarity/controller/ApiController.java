package com.mariabekiarova.docsimilarity.controller;

import com.mariabekiarova.docsimilarity.dto.Requests;
import com.mariabekiarova.docsimilarity.dto.Responses;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.model.DocumentComparison;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import com.mariabekiarova.docsimilarity.service.Ranking;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ApiController {
    private final ComparisonService comparisons;
    private final DocumentAnalysisService analyses;
    private final AnalysisLimits limits;

    public ApiController(ComparisonService comparisons, DocumentAnalysisService analyses, AnalysisLimits limits) {
        this.comparisons = comparisons;
        this.analyses = analyses;
        this.limits = limits;
    }

    @PostMapping(value = "/comparisons", consumes = "application/json")
    public Responses.Comparison compare(@Valid @RequestBody Requests.Comparison input) {
        limits.checkDocument(input.textA());
        limits.checkDocument(input.textB());
        return Responses.Comparison.from(comparisons.compare(input.textA(), input.textB(),
                input.tokenizer(), input.options(), input.metric()));
    }

    @PostMapping(value = "/passages", consumes = "application/json")
    public Responses.Search passage(@Valid @RequestBody Requests.Passage input) {
        var match = comparisons.longestPassage(input.textA(), input.textB(), input.tokenizer(),
                input.options(), input.minimumMatchLength() == null ? 1 : input.minimumMatchLength());
        return new Responses.Search(match.isPresent(), match.map(Responses.Match::from).orElse(null));
    }

    @PostMapping(value = "/analyses/reference", consumes = "application/json")
    public Responses.Analysis reference(@Valid @RequestBody Requests.Reference input) {
        var results = analyses.against(input.reference().document(),
                input.candidates().stream().map(Requests.Input::document).toList(),
                input.tokenizer(), input.options(), input.metric());
        return ranked(Responses.Mode.REFERENCE, input.metric(), input.tokenizer(), results, input.topK());
    }

    @PostMapping(value = "/analyses/pairs", consumes = "application/json")
    public Responses.Analysis pairs(@Valid @RequestBody Requests.Pairs input) {
        var results = analyses.allPairs(input.documents().stream().map(Requests.Input::document).toList(),
                input.tokenizer(), input.options(), input.metric());
        return ranked(Responses.Mode.ALL_PAIRS, input.metric(), input.tokenizer(), results, input.topK());
    }

    private Responses.Analysis ranked(Responses.Mode mode, Metric metric, TokenizationStrategy strategy,
                                       List<DocumentComparison> results, Integer topK) {
        var ranked = topK == null ? Ranking.rank(results) : Ranking.rank(results, topK);
        return new Responses.Analysis(mode, metric, strategy, results.size(), ranked.size(),
                ranked.stream().map(Responses.Pair::from).toList());
    }

    @GetMapping("/metrics")
    public List<Responses.MetricInfo> metrics() {
        return Arrays.stream(Metric.values()).map(Responses.MetricInfo::from).toList();
    }

    @GetMapping("/health")
    public Responses.Health health() {
        return new Responses.Health("UP", "DocSimilarity Engine");
    }
}
