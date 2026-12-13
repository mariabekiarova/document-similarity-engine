package com.mariabekiarova.docsimilarity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {
    private static final String ROOT = "/api/v1/";
    private static final Map<String, String> INPUTS = Map.of(
            "comparisons", "ComparisonRequest", "passages", "PassageRequest",
            "analyses/reference", "ReferenceRequest", "analyses/pairs", "PairsRequest");
    private static final Map<String, String> OUTPUTS = Map.of(
            "comparisons", "ComparisonResponse", "passages", "SearchResponse",
            "analyses/reference", "AnalysisResponse", "analyses/pairs", "AnalysisResponse",
            "metrics", "MetricInfoResponse", "health", "HealthResponse");

    @Autowired MockMvc mvc;
    @Autowired JsonMapper mapper;
    private JsonNode spec;

    @BeforeEach
    void loadSpec() throws Exception {
        spec = mapper.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
    }

    private JsonNode schema(String name) {
        return spec.at("/components/schemas/" + name).require();
    }

    private JsonNode resolve(JsonNode node) {
        return node.has("$ref") ? spec.at(node.get("$ref").asString().substring(1)).require() : node.require();
    }

    @Test
    void onlyBusinessOperationsAndCorrectMediaTypes() {
        assertEquals("3.1.0", spec.get("openapi").asString());
        assertEquals("DocSimilarity Engine API", spec.at("/info/title").asString());
        assertEquals("0.1.0", spec.at("/info/version").asString());
        assertEquals("/", spec.at("/servers/0/url").asString());
        assertEquals(6, spec.get("paths").size());
        var ids = new HashSet<String>();
        OUTPUTS.forEach((route, output) -> {
            var path = spec.get("paths").get(ROOT + route);
            boolean scoring = INPUTS.containsKey(route);
            assertEquals(1, path.size());
            var op = path.get(scoring ? "post" : "get");
            assertTrue(ids.add(op.get("operationId").asString()));
            var responses = op.get("responses");
            var result = responses.at("/200/content/application~1json/schema");
            assertEquals(schema(output), resolve(route.equals("metrics") ? result.get("items") : result));
            if (scoring) {
                assertTrue(op.at("/requestBody/required").asBoolean());
                assertEquals(schema(INPUTS.get(route)), resolve(op.at("/requestBody/content/application~1json/schema")));
            }
            var errors = scoring ? Set.of("400", "413", "415", "422", "500") : Set.of("500");
            assertEquals(errors.size() + 1, responses.size());
            for (String code : errors) {
                var problem = responses.get(code).at("/content/application~1problem+json");
                assertEquals(schema("ApiProblem"), resolve(problem.get("schema")));
                assertEquals(Integer.parseInt(code), problem.at("/example/status").asInt());
            }
        });
        assertEquals("string", schema("ApiProblem").at("/properties/code/type").asString());
        assertFalse(spec.toString().matches("(?is).*(users[/\\\\]|private-reference|programming[0-9]+|file:/).*"));
    }

    @Test
    void requiredFieldsNullabilityAndNestedConstraints() {
        var required = Map.of("ComparisonRequest", Set.of("textA", "textB", "metric"),
                "PassageRequest", Set.of("textA", "textB"), "DocumentInput", Set.of("id", "content"),
                "ReferenceRequest", Set.of("reference", "candidates", "metric"),
                "PairsRequest", Set.of("documents", "metric"));
        required.forEach((name, fields) -> {
            var model = schema(name);
            var actualFields = new HashSet<String>();
            model.get("required").forEach(field -> actualFields.add(field.asString()));
            assertEquals(fields, actualFields);
            assertFalse(model.get("additionalProperties").asBoolean());
            if (!name.endsWith("Request")) return;
            var props = model.get("properties");
            assertEquals("WORD", props.at("/strategy/default").asString());
            assertEquals(mapper.readTree("[\"WORD\",\"CHARACTER\"]"), props.at("/strategy/anyOf/0/enum"));
            assertFalse(props.at("/caseSensitive/default").asBoolean());
            assertTrue(props.at("/normalizeWhitespace/default").asBoolean());
            for (String key : props.propertyNames()) {
                if (!fields.contains(key)) assertEquals("null", props.get(key).at("/anyOf/1/type").asString());
            }
            if (props.has("metric")) {
                assertEquals(mapper.readTree("[\"JACCARD\",\"COSINE\",\"LCS\"]"), props.at("/metric/enum"));
            }
        });
        assertEquals(1, schema("PassageRequest").at("/properties/minimumMatchLength/default").asInt());
        assertEquals(1, schema("PairsRequest").at("/properties/topK/anyOf/0/minimum").asInt());
        assertEquals(128, schema("DocumentInput").at("/properties/id/maxLength").asInt());
        assertFalse(schema("DocumentInput").at("/properties/content").has("minLength"));
        assertEquals(schema("DocumentInput"), resolve(schema("PairsRequest").at("/properties/documents/items")));
        var passage = schema("SearchResponse").at("/properties/passage/anyOf");
        assertEquals(schema("MatchResponse"), resolve(passage.get(0)));
        assertEquals("null", passage.get(1).get("type").asString());
        for (String name : Set.of("ComparisonResponse", "PairResponse")) {
            assertEquals(0, schema(name).at("/properties/score/minimum").asInt());
            assertEquals(1, schema(name).at("/properties/score/maximum").asInt());
        }
    }

    @Test
    void replayPublishedExamplesAgainstRealServices() throws Exception {
        for (var route : INPUTS.keySet()) {
            var op = spec.get("paths").get(ROOT + route).get("post");
            var inputs = op.at("/requestBody/content/application~1json/examples");
            var outputs = op.at("/responses/200/content/application~1json/examples");
            assertEquals(switch (route) { case "comparisons" -> 3; case "passages" -> 2; default -> 1; }, inputs.size());
            for (String name : inputs.propertyNames()) {
                var input = inputs.get(name).get("value");
                var actual = mapper.readTree(mvc.perform(post(ROOT + route).contentType("application/json")
                        .content(input.toString())).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
                var expected = outputs.get(name).get("value");
                if (name.equals("Cosine")) {
                    assertEquals(0.8, actual.get("score").asDouble(), 1e-12);
                    assertEquals(0.8, expected.get("score").asDouble(), 1e-12);
                    assertEquals(expected.get("metric"), actual.get("metric"));
                } else {
                    assertEquals(expected, actual, name);
                }
            }
        }
    }
}
