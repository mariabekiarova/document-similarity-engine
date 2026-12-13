package com.mariabekiarova.docsimilarity.dto;

import com.mariabekiarova.docsimilarity.model.Document;
import com.mariabekiarova.docsimilarity.model.TextProcessingOptions;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import com.mariabekiarova.docsimilarity.tokenizer.TokenizationStrategy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Requests {
    private Requests() {}

    // Preserve missing lists and null elements for Jakarta Validation.
    private static List<Input> snapshot(List<Input> inputs) {
        return inputs == null ? null : Collections.unmodifiableList(new ArrayList<>(inputs));
    }

    public interface Settings {
        TokenizationStrategy strategy();
        Boolean caseSensitive();
        Boolean normalizeWhitespace();

        default TokenizationStrategy tokenizer() {
            return strategy() == null ? TokenizationStrategy.WORD : strategy();
        }

        default TextProcessingOptions options() {
            return new TextProcessingOptions(Boolean.TRUE.equals(caseSensitive()),
                    !Boolean.FALSE.equals(normalizeWhitespace()));
        }
    }

    @Schema(name = "ComparisonRequest")
    public record Comparison(@NotNull String textA, @NotNull String textB, @NotNull Metric metric,
                             TokenizationStrategy strategy, Boolean caseSensitive,
                             Boolean normalizeWhitespace) implements Settings {
        @Override public String toString() { return "Comparison[redacted]"; }
    }

    @Schema(name = "PassageRequest")
    public record Passage(@NotNull String textA, @NotNull String textB, @Positive Integer minimumMatchLength,
                          TokenizationStrategy strategy, Boolean caseSensitive,
                          Boolean normalizeWhitespace) implements Settings {
        @Override public String toString() { return "Passage[redacted]"; }
    }

    @Schema(name = "DocumentInput")
    public record Input(@NotBlank @Size(max = 128) String id, @NotNull String content) {
        public Document document() {
            return new Document(id, content);
        }

        @Override public String toString() { return "Input[redacted]"; }
    }

    @Schema(name = "ReferenceRequest")
    public record Reference(@NotNull @Valid Input reference, @NotNull List<@NotNull @Valid Input> candidates,
                            @NotNull Metric metric, TokenizationStrategy strategy, Boolean caseSensitive,
                            Boolean normalizeWhitespace, @Positive Integer topK) implements Settings {
        public Reference {
            candidates = snapshot(candidates);
        }

        @Override public String toString() { return "Reference[redacted]"; }
    }

    @Schema(name = "PairsRequest")
    public record Pairs(@NotNull List<@NotNull @Valid Input> documents, @NotNull Metric metric,
                        TokenizationStrategy strategy, Boolean caseSensitive,
                        Boolean normalizeWhitespace, @Positive Integer topK) implements Settings {
        public Pairs {
            documents = snapshot(documents);
        }

        @Override public String toString() { return "Pairs[redacted]"; }
    }
}
