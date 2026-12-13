package com.mariabekiarova.docsimilarity.exception;

import com.mariabekiarova.docsimilarity.config.BodyGuard;
import com.mariabekiarova.docsimilarity.model.AnalysisLimits;
import com.mariabekiarova.docsimilarity.service.DocumentAnalysisService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.ErrorResponse;
import java.net.URI;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ProblemDetail method(HttpRequestMethodNotSupportedException failure, HttpServletRequest request,
                                HttpServletResponse response) {
        response.setHeader("Allow", String.join(", ", failure.getHeaders().getAllow()
                .stream().map(Object::toString).toList()));
        return handle(failure, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handle(Exception failure, HttpServletRequest request) {
        var result = describe(failure);
        Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        result.setInstance(URI.create(route instanceof String path && path.startsWith("/api/v1/")
                ? path : "/api/v1"));
        return result;
    }

    private ProblemDetail describe(Exception failure) {
        return switch (failure) {
            case AnalysisLimits.Exceeded limit -> problem(422, "Analysis limit exceeded",
                    "ANALYSIS_LIMIT_EXCEEDED", limit.getMessage());
            case BodyGuard.TooLarge ignored -> problem(413, "Content too large",
                    "BODY_TOO_LARGE", "The request exceeds the configured byte limit.");
            case DocumentAnalysisService.DuplicateId ignored -> problem(400, "Invalid request",
                    "DUPLICATE_ID", "Document identifiers must be unique.");
            case MethodArgumentNotValidException ignored -> problem(400, "Invalid request",
                    "INVALID_FIELDS", "Check required fields, document identifiers and positive integer settings.");
            case HttpMessageNotReadableException ignored -> problem(400, "Invalid request",
                    "INVALID_JSON", "Check JSON syntax, field types and supported identifiers.");
            case HttpMediaTypeNotSupportedException ignored -> problem(415, "Unsupported media type",
                    "UNSUPPORTED_MEDIA_TYPE", "Submit application/json.");
            case HttpRequestMethodNotSupportedException ignored -> problem(405, "Method not allowed",
                    "METHOD_NOT_ALLOWED", "Use a supported HTTP method.");
            case NoHandlerFoundException ignored -> missing();
            case NoResourceFoundException ignored -> missing();
            case ErrorResponse error when error.getStatusCode().is4xxClientError() ->
                    problem(error.getStatusCode().value(), "Request rejected", "REQUEST_REJECTED",
                            "Check the request and supported media types.");
            default -> problem(500, "Internal server error", "INTERNAL_ERROR", "Request processing failed.");
        };
    }

    private ProblemDetail missing() {
        return problem(404, "Not found", "NOT_FOUND", "No such endpoint.");
    }

    private ProblemDetail problem(int status, String title, String code, String detail) {
        var problem = ProblemDetail.forStatus(status);
        problem.setTitle(title);
        problem.setDetail(detail);
        problem.setProperty("code", code);
        return problem;
    }
}
