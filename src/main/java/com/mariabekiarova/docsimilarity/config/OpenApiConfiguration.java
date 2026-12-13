package com.mariabekiarova.docsimilarity.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {
    private static final String JSON = "application/json";

    @Bean
    OpenAPI documentation() {
        return new OpenAPI().info(new Info().title("DocSimilarity Engine API").version("0.1.0")
                .description("""
                        A Java backend API for lexical document similarity, Unicode-aware text processing, sequence matching and multiple-document analysis.

                        Compare vocabulary, term frequencies or ordered tokens. Find a consecutive passage or rank reference and all-pairs results deterministically. Scores measure lexical overlap, not semantic meaning.

                        Omitted or null settings use WORD, case-insensitive NFC, normalized whitespace, minimum length 1 and all results. Scoring requires an explicit metric. Empty text is valid.

                        Provisional limits are 8 MiB of UTF-8 JSON, 100,000 UTF-16 units per document, 50 documents including the reference, 1,000,000 combined content units and 10,000,000 token cells per sequence calculation or summed LCS batch. Supplementary characters occupy two UTF-16 units. Use fictional data locally.
                        """))
                .servers(List.of(new Server().url("/")))
                .tags(List.of(new Tag().name("Similarity"), new Tag().name("Document Analysis"),
                        new Tag().name("Application Information")));
    }

    @Bean
    OpenApiCustomizer contracts(JsonMapper mapper) throws IOException {
        JsonNode examples;
        try (var stream = new ClassPathResource("openapi/examples.json").getInputStream()) {
            examples = mapper.readTree(stream);
        }
        return api -> {
            api.getComponents().getSchemas().forEach((name, model) -> refine(name, model));
            api.getComponents().addSchemas("ApiProblem", problemSchema());
            api.getPaths().forEach((path, item) -> item.readOperations().forEach(operation -> {
                var responses = operation.getResponses();
                var success = responses.get("200").getContent();
                if (success.containsKey("*/*")) {
                    success.addMediaType(JSON, success.remove("*/*"));
                }
                addError(operation, path, 500, "Internal server error", "INTERNAL_ERROR", "Request processing failed.");
                if (operation.getRequestBody() == null) {
                    if (operation.getOperationId().equals("checkHealth")) {
                        success.get(JSON).setExample(Map.of("status", "UP", "application", "DocSimilarity Engine"));
                    }
                    return;
                }
                for (var entry : examples) {
                    if (operation.getOperationId().equals(entry.get("operation").asString())) {
                        String name = entry.get("name").asString();
                        operation.getRequestBody().getContent().get(JSON)
                                .addExamples(name, new Example().value(entry.get("request")));
                        success.get(JSON).addExamples(name, new Example().value(entry.get("response")));
                    }
                }
                boolean batch = path.contains("/analyses/");
                addError(operation, path, 400, "Invalid request", "INVALID_FIELDS",
                        "Check required fields, document identifiers and positive integer settings.");
                responses.get("400").setDescription("INVALID_FIELDS or INVALID_JSON"
                        + (batch ? " or DUPLICATE_ID" : ""));
                addError(operation, path, 413, "Content too large", "BODY_TOO_LARGE",
                        "The request exceeds the configured byte limit.");
                addError(operation, path, 415, "Unsupported media type", "UNSUPPORTED_MEDIA_TYPE",
                        "Submit application/json.");
                addError(operation, path, 422, "Analysis limit exceeded", "ANALYSIS_LIMIT_EXCEEDED",
                        "Dynamic programming budget exceeded (10000000 cells)");
            }));
        };
    }

    private static void addError(Operation op, String path, int status, String title, String code, String detail) {
        var media = new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiProblem"))
                .example(Map.of("title", title, "status", status, "code", code, "detail", detail,
                        "instance", status == 415 ? "/api/v1" : path));
        op.getResponses().addApiResponse(Integer.toString(status), new ApiResponse().description(title)
                .content(new Content().addMediaType("application/problem+json", media)));
    }

    private static Schema<?> problemSchema() {
        var fields = List.of("title", "detail", "instance", "code", "status");
        var schema = new Schema<>();
        schema.setTypes(Set.of("object"));
        schema.setRequired(fields);
        for (String field : fields) {
            schema.addProperty(field, new Schema<>().types(Set.of(field.equals("status") ? "integer" : "string")));
        }
        return schema;
    }

    private static void refine(String name, Schema<?> schema) {
        var properties = schema.getProperties();
        if (properties == null) {
            return;
        }
        if (name.endsWith("Response")) {
            schema.setRequired(new ArrayList<>(properties.keySet()));
        } else {
            schema.setAdditionalProperties(false);
        }
        for (String key : List.copyOf(properties.keySet())) {
            Schema<?> field = properties.get(key);
            switch (key) {
                case "textA", "textB", "content" -> field.setDescription("May be empty. Maximum 100,000 UTF-16 units.");
                case "id", "idA", "idB" -> {
                    if (!name.equals("MetricInfoResponse")) {
                        field.setMinLength(1);
                        field.setMaxLength(128);
                        field.setDescription("Nonblank, case-sensitive, unique. Java enforces 128 UTF-16 units.");
                    }
                }
                case "documents" -> field.setMaxItems(50);
                case "candidates" -> field.setMaxItems(49);
                case "score" -> field.minimum(BigDecimal.ZERO).maximum(BigDecimal.ONE);
                case "totalComparisons" -> field.description("All evaluated pairs before ranking and Top K").minimum(BigDecimal.ZERO);
                case "returnedResults" -> field.description("Number of entries in results after Top K").minimum(BigDecimal.ZERO);
                case "tokenCountA", "tokenCountB", "startTokenA",
                     "startTokenB" -> field.setMinimum(BigDecimal.ZERO);
                case "length", "topK", "minimumMatchLength" -> field.setMinimum(BigDecimal.ONE);
                default -> { }
            }
            if (key.equals("passage") || (name.endsWith("Request") && !schema.getRequired().contains(key))) {
                var optional = new Schema<>().addAnyOfItem(field)
                        .addAnyOfItem(new Schema<>().types(Set.of("null")));
                switch (key) {
                    case "strategy" -> optional.setDefault("WORD");
                    case "caseSensitive" -> optional.setDefault(false);
                    case "normalizeWhitespace" -> optional.setDefault(true);
                    case "minimumMatchLength" -> optional.setDefault(1);
                    case "topK" -> optional.setDescription("Omit or pass null to return all ranked results.");
                    case "passage" -> optional.setDescription("Null when found is false.");
                    default -> { }
                }
                properties.put(key, optional);
            }
        }
    }
}
