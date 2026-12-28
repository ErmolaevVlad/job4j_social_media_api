package ru.job4j.socialmediaapi.controller.advice;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.OfferFriendshipController;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.exception.*;

@RestControllerAdvice(assignableTypes = OfferFriendshipController.class)
public class OfferFriendshipExceptionHandler {

    @ExceptionHandler(SelfFriendshipException.class)
    public ProblemDetail handleSelfFriendship(SelfFriendshipException ex, HttpServletRequest request) {
        return ProblemDetails.of(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.SELF_FRIEND_REQUEST, request);
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyProcessedException.class,
            OfferFriendshipAlreadyRejectedException.class
    })
    public ProblemDetail handleRejectedOrProcessed(RuntimeException ex, HttpServletRequest request) {
        return ProblemDetails.of(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_REJECTED, request);
    }

    @ExceptionHandler({
            DuplicateFriendshipRequestException.class,
            OfferFriendshipAlreadyAcceptedException.class,
            DuplicateFriendshipException.class
    })
    public ResponseEntity<Void> handleNoContent() {
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(FriendRequestActorMismatchException.class)
    public ProblemDetail handleFriendRequestActorMismatch(FriendRequestActorMismatchException ex, HttpServletRequest request) {
        return ProblemDetails.of(HttpStatus.FORBIDDEN, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_ACTOR_MISMATCH, request);
    }
}