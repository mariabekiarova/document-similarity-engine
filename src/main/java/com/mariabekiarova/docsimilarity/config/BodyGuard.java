package com.mariabekiarova.docsimilarity.config;

import com.mariabekiarova.docsimilarity.dto.Requests;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;

@ControllerAdvice
public final class BodyGuard extends RequestBodyAdviceAdapter {
    public static final class TooLarge extends RuntimeException {}

    private final int maximum;
    private final AnalysisLimits limits;

    public BodyGuard(@Value("${analysis.max-body-bytes}") int maximum, AnalysisLimits limits) {
        if (maximum < 1 || maximum == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid body byte limit");
        }
        this.maximum = maximum;
        this.limits = limits;
    }

    @Override
    public boolean supports(MethodParameter parameter, Type type, Class<? extends HttpMessageConverter<?>> converter) {
        return true;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage input, MethodParameter parameter, Type type,
                                           Class<? extends HttpMessageConverter<?>> converter) throws IOException {
        // Count actual bytes including trailing whitespace, even without Content-Length.
        byte[] bytes = input.getBody().readNBytes(maximum + 1);
        if (bytes.length > maximum) {
            throw new TooLarge();
        }
        return new HttpInputMessage() {
            @Override public InputStream getBody() { return new ByteArrayInputStream(bytes); }
            @Override public HttpHeaders getHeaders() { return input.getHeaders(); }
        };
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage input, MethodParameter parameter,
                                Type type, Class<? extends HttpMessageConverter<?>> converter) {
        // Bound cascading validation before creating one violation per invalid list element.
        long count = switch (body) {
            case Requests.Reference r when r.candidates() != null -> 1L + r.candidates().size();
            case Requests.Pairs p when p.documents() != null -> p.documents().size();
            default -> 0;
        };
        if (count > limits.maxDocuments()) {
            throw new AnalysisLimits.Exceeded("Batch exceeds " + limits.maxDocuments() + " documents");
        }
        return body;
    }
}
