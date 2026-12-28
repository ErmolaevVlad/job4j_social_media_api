package ru.job4j.socialmediaapi.controller.advice;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.logging.RequestIdFilter;

import java.util.List;

public final class ProblemDetails {

    public record Violation(String field, String message) {
    }

    private ProblemDetails() {
    }

    public static ProblemDetail of(HttpStatus status, String detail, ApiErrorCode code, HttpServletRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.getValue());
        if (request != null) {
            problem.setProperty("requestId", request.getAttribute(RequestIdFilter.ATTRIBUTE));
        }
        return problem;
    }

    public static ProblemDetail of(HttpStatus status,
                                   String detail,
                                   ApiErrorCode code,
                                   HttpServletRequest request,
                                   List<Violation> violations) {
        var problem = of(status, detail, code, request);
        problem.setProperty("violations", violations);
        return problem;
    }
}
