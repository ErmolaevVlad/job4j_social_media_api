package ru.job4j.socialmediaapi.controller.advice;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableJson(HttpServletRequest request) {
        return ProblemDetails.of(
                HttpStatus.BAD_REQUEST,
                "Не удалось прочитать JSON запроса.",
                ApiErrorCode.MALFORMED_JSON,
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        var violations = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new ProblemDetails.Violation(err.getField(), err.getDefaultMessage()))
                .toList();

        return ProblemDetails.of(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации запроса",
                ApiErrorCode.VALIDATION_ERROR,
                request,
                violations
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        var violations = ex.getConstraintViolations().stream()
                .map(v -> new ProblemDetails.Violation(
                        extractFieldName(v.getPropertyPath().toString()),
                        v.getMessage()
                ))
                .toList();

        return ProblemDetails.of(
                HttpStatus.BAD_REQUEST,
                "Ошибка валидации параметров запроса",
                ApiErrorCode.VALIDATION_ERROR,
                request,
                violations
        );
    }

    private String extractFieldName(String propertyPath) {
        int lastDot = propertyPath.lastIndexOf('.');
        return lastDot != -1 ? propertyPath.substring(lastDot + 1) : propertyPath;
    }
}
