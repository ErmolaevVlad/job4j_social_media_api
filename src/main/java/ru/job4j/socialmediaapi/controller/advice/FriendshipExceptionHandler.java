package ru.job4j.socialmediaapi.controller.advice;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.FriendshipController;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.exception.FriendNotFoundException;

@RestControllerAdvice(assignableTypes = FriendshipController.class)
public class FriendshipExceptionHandler {

    @ExceptionHandler(FriendNotFoundException.class)
    public ProblemDetail handleFriendNotFound(FriendNotFoundException ex, HttpServletRequest request) {
        return ProblemDetails.of(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                ApiErrorCode.USER_NOT_FOUND,
                request
        );
    }
}
