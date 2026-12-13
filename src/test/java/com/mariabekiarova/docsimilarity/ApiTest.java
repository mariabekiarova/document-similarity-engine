package com.mariabekiarova.docsimilarity;

import com.mariabekiarova.docsimilarity.exception.ApiErrors;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.service.ComparisonService;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import com.mariabekiarova.docsimilarity.similarity.Metric;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
    private static final String ROOT = "/api/v1/";
    private static final String PAIRS = "analyses/pairs";
    private static final String REF = "analyses/reference";
    private static final String COMPARE = "comparisons";
    private static final String MATCH = "passages";
    @Autowired MockMvc mvc;

    private ResultActions submit(String endpoint, String json) throws Exception {
        return mvc.perform(post(ROOT + endpoint).contentType("application/json").content(json));
    }

    private void error(String endpoint, String body, int expected) throws Exception {
        submit(endpoint, body).andExpect(status().is(expected))
                .andExpect(jsonPath("$.status").value(expected))
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.instance").value(ROOT + endpoint))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(content().string(not(containsString("PRIVATE"))))
                .andExpect(content().string(not(containsString("Users"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void contextLoadsCoreAndLocalDefaults(@Autowired ComparisonService single,
                                          @Autowired DocumentAnalysisService batch,
                                          @Autowired AnalysisLimits limits, @Autowired Environment env) {
        assertNotNull(single);
        assertNotNull(batch);
        assertEquals(AnalysisLimits.DEFAULT, limits);
        assertEquals("127.0.0.1", env.getProperty("server.address"));
        assertEquals("8388608", env.getProperty("analysis.max-body-bytes"));
        assertEquals("docsimilarity-engine", env.getProperty("spring.application.name"));
    }

    @ParameterizedTest
    @CsvSource({"JACCARD,0.5", "COSINE,0.6666666666666666", "LCS,0.6666666666666666"})
    void comparesWordsWithDefaults(String metric, double expected) throws Exception {
        submit(COMPARE, """
                {"textA":"Java PYTHON SQL","textB":"java python React","metric":"%s"}
                """.formatted(metric)).andExpect(status().isOk())
                .andExpect(jsonPath("$.metric").value(metric)).andExpect(jsonPath("$.strategy").value("WORD"))
                .andExpect(jsonPath("$.tokenCountA").value(3)).andExpect(jsonPath("$.tokenCountB").value(3))
                .andExpect(jsonPath("$.score", closeTo(expected, 1e-12)));
    }

    @Test
    void characterSettingsDoNotLeakBetweenRequests() throws Exception {
        String body = """
                {"textA":"Я  😀","textB":"я 😀","metric":"LCS","strategy":"CHARACTER",
                 "caseSensitive":%s,"normalizeWhitespace":%s}
                """;
        submit(COMPARE, body.formatted(true, false)).andExpect(jsonPath("$.tokenCountA").value(4))
                .andExpect(jsonPath("$.score", closeTo(4.0 / 7, 1e-12)));
        submit(COMPARE, body.formatted("null", "null")).andExpect(jsonPath("$.score").value(1.0));
        submit(COMPARE, """
                {"textA":"","textB":"","metric":"COSINE"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.score").value(0.0));
    }

    @Test
    void rejectsInvalidJsonAndRequiredInputsWithoutEchoingText() throws Exception {
        String valid = """
                {"textA":"PRIVATE","textB":"b","metric":"LCS","strategy":"WORD"}
                """;
        for (String invalid : new String[]{valid.replace("LCS", "PRIVATE"), valid.replace("WORD", "X"),
                valid.replace("textA", "other"), valid.replace("\"PRIVATE\"", "null"),
                valid.replace("\"textA\":\"PRIVATE\",", ""), valid.replace("\"metric\":\"LCS\",", ""),
                valid.replace("\"LCS\"", "1"), valid.replace("\"PRIVATE\"", "123"),
                valid.replace("\"LCS\"", "null"), valid + "{}", "{PRIVATE", "{}"}) {
            error(COMPARE, invalid, 400);
        }
    }

    @Test
    void protectsAllRawComparisonsAndBothQuadraticOperations() throws Exception {
        String template = """
                {"textA":"%s","textB":"%s","strategy":"CHARACTER","metric":"%s"}
                """;
        for (Metric metric : Metric.values()) {
            error(COMPARE, template.formatted("a".repeat(100001), "", metric), 422);
        }
        String longText = "x".repeat(3200);
        error(COMPARE, template.formatted(longText, longText, "LCS"), 422);
        error(MATCH, """
                {"textA":"%s","textB":"%s","strategy":"CHARACTER"}
                """.formatted(longText, longText), 422);
    }

    @Test
    void passageIndicesAndMinimum() throws Exception {
        String request = """
                {"textA":"x Я moon","textB":"я MOON y","minimumMatchLength":%d}
                """;
        submit(MATCH, request.formatted(2)).andExpect(status().isOk()).andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.passage.startTokenA").value(1))
                .andExpect(jsonPath("$.passage.startTokenB").value(0))
                .andExpect(jsonPath("$.passage.length").value(2))
                .andExpect(jsonPath("$.passage.tokens", contains("я", "moon")));
        for (String body : new String[]{request.formatted(3), "{\"textA\":\"\",\"textB\":\"\"}"}) {
            submit(MATCH, body).andExpect(status().isOk()).andExpect(jsonPath("$.found").value(false))
                    .andExpect(jsonPath("$.passage").value(nullValue()));
        }
        error(MATCH, request.formatted(0), 400);
    }

    @Test
    void referenceRankingAndCounts() throws Exception {
        submit(REF, """
                {"reference":{"id":"A","content":"Java Python SQL"},"metric":"JACCARD","topK":2,
                "candidates":[{"id":"B","content":"Java Python React"},{"id":"C","content":"Rust"},
                {"id":"D","content":"Java Python SQL"}]}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.mode").value("REFERENCE"))
                .andExpect(jsonPath("$.totalComparisons").value(3)).andExpect(jsonPath("$.returnedResults").value(2))
                .andExpect(jsonPath("$.results[*].idB", contains("D", "B")))
                .andExpect(jsonPath("$.results[0].score").value(1.0))
                .andExpect(jsonPath("$.results[1].score").value(0.5));
    }

    @Test
    void allPairsCanonicalTiesAndTopK() throws Exception {
        String body = """
                {"documents":[{"id":"C","content":"x"},{"id":"B","content":"a"},{"id":"A","content":"a"}],
                "metric":"COSINE","topK":%s}
                """;
        submit(PAIRS, body.formatted("null")).andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ALL_PAIRS")).andExpect(jsonPath("$.totalComparisons").value(3))
                .andExpect(jsonPath("$.results[*].idA", contains("A", "A", "B")))
                .andExpect(jsonPath("$.results[*].idB", contains("B", "C", "C")))
                .andExpect(jsonPath("$.results[0].score").value(1.0));
        submit(PAIRS, body.formatted(1)).andExpect(jsonPath("$.returnedResults").value(1));
        error(PAIRS, body.formatted(-1), 400);
    }

    private String batch(int count, int size) {
        String documents = IntStream.range(0, count)
                .mapToObj(i -> """
                        {"id":"%d","content":"%s"}
                        """.formatted(i, "x".repeat(size))).collect(Collectors.joining(","));
        return """
                {"metric":"LCS","strategy":"CHARACTER","documents":[%s]}
                """.formatted(documents);
    }

    @Test
    void validatesNestedDocumentsAndBatches() throws Exception {
        error(PAIRS, batch(51, 0), 422);
        error(PAIRS, batch(11, 100000).replace("LCS", "COSINE"), 422);
        error(PAIRS, batch(3, 2000), 422);
        error(PAIRS, batch(2, 1).replace("\"1\"", "\"0\""), 400);
        error(PAIRS, batch(1, 0).replace("\"0\"", "\"" + "i".repeat(129) + "\""), 400);
        error(PAIRS, batch(0, 0).replace("[]", "[null]"), 400);
        error(PAIRS, batch(1, 0).replace("\"0\"", "\" \""), 400);
        error(PAIRS, batch(1, 0).replace("\"content\":\"\"", "\"content\":null"), 400);
        error(PAIRS, "{\"metric\":\"LCS\"}", 400);
        error(REF, """
                {"metric":"LCS","reference":{"id":"A","content":""},"candidates":[{"id":"A","content":"PRIVATE"}]}
                """, 400);
    }

    @Test
    void insufficientBatchesAreValid() throws Exception {
        for (int count : new int[]{0, 1}) {
            submit(PAIRS, batch(count, 0)).andExpect(status().isOk()).andExpect(jsonPath("$.results").isEmpty());
        }
        submit(REF, """
                {"metric":"JACCARD","reference":{"id":"A","content":""},"candidates":[]}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.totalComparisons").value(0));
    }

    @Test
    void discoveryAndHealth() throws Exception {
        mvc.perform(get(ROOT + "health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("DocSimilarity Engine"));
        mvc.perform(get(ROOT + "metrics")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(Arrays.stream(Metric.values()).map(Enum::name).toArray())))
                .andExpect(jsonPath("$[*].orderMatters", contains(false, false, true)))
                .andExpect(jsonPath("$[*].repetitionsMatter", contains(false, true, true)));
    }

    @Test
    void errorsRemainSafeAndUnexpectedFailuresStayServerErrors() throws Exception {
        mvc.perform(get(ROOT + "missing")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(post(ROOT + COMPARE).contentType("text/plain").content("PRIVATE"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.status").value(415));
        var problem = new ApiErrors().handle(new IllegalArgumentException("PRIVATE"),
                new org.springframework.mock.web.MockHttpServletRequest());
        assertEquals(500, problem.getStatus());
        assertFalse(problem.toString().contains("PRIVATE"));
    }
}
