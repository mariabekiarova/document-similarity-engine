package com.mariabekiarova.docsimilarity;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "analysis.max-body-bytes=256")
class ServerTest {
    @LocalServerPort int port;

    private HttpResponse<String> send(String body, boolean chunked) throws Exception {
        var bytes = HttpRequest.BodyPublishers.ofString(body);
        var publisher = chunked ? HttpRequest.BodyPublishers.fromPublisher(bytes) : bytes;
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/passages"))
                .timeout(Duration.ofSeconds(10)).header("Content-Type", "application/json")
                .POST(publisher).build();
        try (var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void exactByteBoundaryIncludesMultibyteTextAndTrailingSpaces() throws Exception {
        String json = """
                {"textA":"Я","textB":"Я"}
                """;
        String boundary = json + " ".repeat(256 - json.getBytes(StandardCharsets.UTF_8).length);
        var ok = send(boundary, true);
        assertEquals(200, ok.statusCode(), ok.body());
        assertTrue(ok.body().contains("я"));
        for (boolean chunked : new boolean[]{true, false}) {
            var rejected = send(boundary + " ", chunked);
            assertEquals(413, rejected.statusCode(), rejected.body());
            assertTrue(rejected.body().contains("BODY_TOO_LARGE"));
            assertFalse(rejected.body().contains("Я"));
        }
    }
}
