package ru.job4j.socialmediaapi.controller.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;

import java.util.List;

public final class ProblemDetails {

    public record Violation(String field, String message) {
    }

    private ProblemDetails() {
    }

    public static ProblemDetail of(HttpStatus status, String detail, ApiErrorCode code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.getValue());
        return problem;
    }

    public static ProblemDetail of(HttpStatus status,
                                   String detail,
                                   ApiErrorCode code,
                                   List<Violation> violations) {
        var problem = of(status, detail, code);
        problem.setProperty("violations", violations);
        return problem;
    }
}
