package com.mariabekiarova.docsimilarity;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplicationTest {
    @Test
    void startupIdentifiesTheBuildAsVerificationOnly() {
        var buffer = new ByteArrayOutputStream();
        try (var output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            Application.printStatus(output);
        }
        assertEquals("DocSimilarity Engine - build verification only" + System.lineSeparator(),
                buffer.toString(StandardCharsets.UTF_8));
    }
}
