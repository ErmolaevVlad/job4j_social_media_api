package ru.job4j.socialmediaapi.controller.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.PostController;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.exception.PostNotFoundException;

@RestControllerAdvice(assignableTypes = PostController.class)
public class PostExceptionHandler {

    @ExceptionHandler(PostNotFoundException.class)
    public ProblemDetail handlePostNotFound(PostNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), ApiErrorCode.POST_NOT_FOUND);
    }

    private ProblemDetail problem(HttpStatus status,
                                  String detail, ApiErrorCode code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code.getValue());
        return problem;
    }
}
