package dev.forge.playground.todo;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ResponseEntity<Object> response = super.handleMethodArgumentNotValid(ex, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail body) {
            enrichProblemDetail(body, request);
            List<Map<String, String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                    .map(error -> Map.of("field", error.getField(), "message", error.getDefaultMessage() != null ? error.getDefaultMessage() : ""))
                    .toList();
            body.setProperty("errors", fieldErrors);
        }
        return response;
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ResponseEntity<Object> response = super.handleHandlerMethodValidationException(ex, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail body) {
            enrichProblemDetail(body, request);
        }
        return response;
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ResponseEntity<Object> response = super.handleHttpMessageNotReadable(ex, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail body) {
            enrichProblemDetail(body, request);
            if (ex.getCause() instanceof tools.jackson.databind.DatabindException cause) {
                String fieldName = cause.getPath().stream()
                        .map(ref -> ref.getPropertyName())
                        .filter(java.util.Objects::nonNull)
                        .collect(java.util.stream.Collectors.joining("."));
                if (!fieldName.isBlank()) {
                    body.setProperty("errors", java.util.List.of(java.util.Map.of("field", fieldName, "message", "Invalid format or value")));
                }
            }
        }
        return response;
    }
    
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> handleResponseStatus(ResponseStatusException ex, ServletWebRequest request) {
        ProblemDetail body = ex.getBody();
        enrichProblemDetail(body, request);
        return handleExceptionInternal(ex, body, ex.getHeaders(), ex.getStatusCode(), request);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Object> handleOptimisticLockingFailure(
            OptimisticLockingFailureException ex, ServletWebRequest request) {
        String ifMatch = request.getHeader(HttpHeaders.IF_MATCH);
        HttpStatus status = (ifMatch != null && !ifMatch.isBlank())
                ? HttpStatus.PRECONDITION_FAILED
                : HttpStatus.CONFLICT;
        ProblemDetail body = ProblemDetail.forStatus(status);
        enrichProblemDetail(body, request);
        return handleExceptionInternal(ex, body, new HttpHeaders(), status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnhandledException(Exception ex, ServletWebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );
        enrichProblemDetail(body, request);
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            @Nullable Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (body instanceof ProblemDetail problemDetail) {
            enrichProblemDetail(problemDetail, request);
        }
        return super.handleExceptionInternal(ex, body, headers, status, request);
    }

    private void enrichProblemDetail(ProblemDetail body, WebRequest request) {
        if (body.getType() == null) {
            body.setType(URI.create("about:blank"));
        }
        if (body.getInstance() == null && request instanceof ServletWebRequest servletWebRequest) {
            body.setInstance(URI.create(servletWebRequest.getRequest().getRequestURI()));
        }
    }
}
