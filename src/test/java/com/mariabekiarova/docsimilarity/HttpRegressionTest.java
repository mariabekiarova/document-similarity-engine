package com.mariabekiarova.docsimilarity;

import com.mariabekiarova.docsimilarity.exception.ApiErrors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HttpRegressionTest {
    @Autowired MockMvc mvc;

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post("/api/v1/" + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void problem(ResultActions result, int http, String code) throws Exception {
        result.andExpect(status().is(http)).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code)).andExpect(jsonPath("$.status").value(http))
                .andExpect(jsonPath("$.trace").doesNotExist()).andExpect(content().string(not(containsString("PRIVATE"))))
                .andExpect(content().string(not(containsString("Users"))));
    }

    @Test
    void unsupportedMethodsAdvertiseAllowedMethods() throws Exception {
        problem(mvc.perform(get("/api/v1/comparisons")).andExpect(header().string("Allow", containsString("POST"))),
                405, "METHOD_NOT_ALLOWED");
        problem(send("health", "{}").andExpect(header().string("Allow", containsString("GET"))), 405, "METHOD_NOT_ALLOWED");
    }

    @Test
    void rejectsAmbiguousAndCoercedJson() throws Exception {
        String prefix = "{\"textA\":\"PRIVATE\",\"textB\":\"a\",";
        for (String end : new String[]{"\"metric\":\"LCS\",\"metric\":\"COSINE\"}", "\"metric\":\"LCS\"} true",
                "\"metric\":\"COSINE\",\"caseSensitive\":\"true\"}", "\"metric\":\"LCS\",\"normalizeWhitespace\":0}",
                "\"metric\":\"LCS\",\"strategy\":1}", "\"metric\":\"LCS\",\"strategy\":\"BAD\"}",
                "\"metric\":0}", "\"metric\":\"BAD\"}"}) {
            problem(send("comparisons", prefix + end), 400, "INVALID_JSON");
        }
        problem(send("passages", prefix + "\"minimumMatchLength\":1.5}"), 400, "INVALID_JSON");
    }

    @Test
    void rejectsMalformedNestedDocuments() throws Exception {
        String body = "{\"documents\":[%s],\"metric\":\"COSINE\"}";
        for (String item : new String[]{"{\"id\":\"PRIVATE\",\"content\":\"\",\"extra\":1}", "5",
                "{\"id\":\"PRIVATE\",\"content\":true}", "{\"id\":\"x\",\"id\":\"y\",\"content\":\"\"}"}) {
            problem(send("analyses/pairs", body.formatted(item)), 400, "INVALID_JSON");
        }
        for (String item : new String[]{"null", "{\"id\":\"PRIVATE\"}", "{\"id\":\"x\",\"content\":null}"}) {
            problem(send("analyses/pairs", body.formatted(item)), 400, "INVALID_FIELDS");
        }
    }

    @Test
    void canonicalBulgarianAndEmoji() throws Exception {
        send("comparisons", """
                {"textA":"Мой 😀","textB":"мой 😀","metric":"LCS","strategy":"CHARACTER"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.score").value(1.0))
                .andExpect(jsonPath("$.tokenCountA").value(5));
    }

    @Test
    void utf16AndCellBoundaries() throws Exception {
        String body = """
                {"textA":"%s","textB":"%s","metric":"%s","strategy":"CHARACTER"}
                """;
        String emoji = "😀".repeat(50000);
        send("comparisons", body.formatted(emoji, "", "COSINE")).andExpect(status().isOk());
        problem(send("comparisons", body.formatted(emoji + "a", "", "COSINE")), 422, "ANALYSIS_LIMIT_EXCEEDED");
        send("comparisons", body.formatted("x".repeat(2500), "x".repeat(4000), "LCS"))
                .andExpect(status().isOk());
        problem(send("comparisons", body.formatted("x".repeat(2501), "x".repeat(4000), "LCS")),
                422, "ANALYSIS_LIMIT_EXCEEDED");
        String pair = """
                {"documents":[{"id":"%s","content":""}],"metric":"LCS"}
                """;
        send("analyses/pairs", pair.formatted("😀".repeat(64))).andExpect(status().isOk());
        problem(send("analyses/pairs", pair.formatted("😀".repeat(64) + "a")), 400, "INVALID_FIELDS");
    }

    @Test
    void exactBatchCapacityAndAggregateLength() throws Exception {
        var documents = IntStream.range(0, 50).mapToObj(i ->
                "{\"id\":\"" + i + "\",\"content\":\"" + "a".repeat(20000) + "\"}").collect(Collectors.joining(","));
        String body = "{\"metric\":\"JACCARD\",\"documents\":[" + documents + "]}";
        send("analyses/pairs", body).andExpect(status().isOk()).andExpect(jsonPath("$.totalComparisons").value(1225));
        problem(send("analyses/pairs", body.replaceFirst("aaaa", "aaaaa")), 422, "ANALYSIS_LIMIT_EXCEEDED");
    }

    @Test
    void largeJsonValuesAndExcessiveTokenCountsAreRejectedDuringParsing() throws Exception {
        problem(send("passages", """
                {"textA":"PRIVATE%s","textB":""}
                """.formatted("x".repeat(300_000))), 400, "INVALID_JSON");
        problem(send("analyses/pairs", """
                {"metric":"LCS","documents":[%snull]}
                """.formatted("null,".repeat(9000))), 400, "INVALID_JSON");
    }

    @Test
    void referenceCountsTowardCapacityBeforeNestedValidation() throws Exception {
        problem(send("analyses/reference", """
                {"reference":{"id":"PRIVATE","content":""},"metric":"LCS","candidates":[%snull]}
                """.formatted("null,".repeat(49))), 422, "ANALYSIS_LIMIT_EXCEEDED");
        problem(send("analyses/reference", """
                {"reference":{"id":"PRIVATE","content":""},"metric":"LCS","candidates":null}
                """), 400, "INVALID_FIELDS");
    }

    @Test
    void concurrentRequestsKeepTheirOwnCaseSettings() throws Exception {
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(4)) {
            var results = IntStream.range(0, 16).mapToObj(i -> pool.submit(() -> {
                boolean sensitive = i % 2 == 0;
                send("comparisons", """
                        {"textA":"A","textB":"a","metric":"LCS","caseSensitive":%s}
                        """.formatted(sensitive)).andExpect(status().isOk())
                        .andExpect(jsonPath("$.score").value(sensitive ? 0.0 : 1.0));
                return true;
            })).toList();
            for (var result : results) {
                result.get();
            }
        }
    }

    @Test
    void frameworkClientErrorsRetainStatusWithoutExposingReason() {
        var failure = new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.CONFLICT, "PRIVATE");
        var problem = new ApiErrors().handle(failure, new org.springframework.mock.web.MockHttpServletRequest());
        org.junit.jupiter.api.Assertions.assertEquals(409, problem.getStatus());
        org.junit.jupiter.api.Assertions.assertFalse(problem.toString().contains("PRIVATE"));
    }

    @RestController
    @org.springframework.context.annotation.Profile("failure-fixture")
    static class FailureFixture {
        @GetMapping("/test-failure")
        public String fail() {
            throw new IllegalStateException("PRIVATE");
        }
    }

    @Test
    void unexpectedExceptionStaysPrivate() throws Exception {
        var isolated = MockMvcBuilders.standaloneSetup(new FailureFixture()).setControllerAdvice(new ApiErrors()).build();
        problem(isolated.perform(get("/test-failure")), 500, "INTERNAL_ERROR");
    }
}
