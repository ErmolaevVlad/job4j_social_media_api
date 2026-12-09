package ru.job4j.socialmediaapi.controller.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.FriendshipDecisionController;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.exception.FriendRequestActorMismatchException;
import ru.job4j.socialmediaapi.exception.OfferFriendshipAlreadyProcessedException;
import ru.job4j.socialmediaapi.exception.OfferFriendshipAlreadyRejectedException;
import ru.job4j.socialmediaapi.exception.OfferFriendshipNotFoundException;

@RestControllerAdvice(assignableTypes = FriendshipDecisionController.class)
public class FriendshipDecisionHandler {

    @ExceptionHandler(FriendRequestActorMismatchException.class)
    public ProblemDetail handleFriendRequestActorMismatch(FriendRequestActorMismatchException ex) {
        return ProblemDetails.of(HttpStatus.FORBIDDEN, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_ACTOR_MISMATCH);
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyProcessedException.class,
            OfferFriendshipAlreadyRejectedException.class
    })
    public ProblemDetail handleRejectedOrProcessed(RuntimeException ex) {
        return ProblemDetails.of(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_REJECTED);
    }

    @ExceptionHandler(OfferFriendshipNotFoundException.class)
    public ProblemDetail handleOfferFriendshipNotFound(OfferFriendshipNotFoundException ex) {
        return ProblemDetails.of(HttpStatus.NOT_FOUND, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_NOT_FOUND);
    }
}
