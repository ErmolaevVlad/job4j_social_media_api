package ru.job4j.socialmediaapi.controller.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.job4j.socialmediaapi.controller.FriendshipDecisionController;
import ru.job4j.socialmediaapi.controller.dto.ApiErrorCode;
import ru.job4j.socialmediaapi.exception.*;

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

    @ExceptionHandler({
            DuplicateFriendshipRequestException.class,
            OfferFriendshipAlreadyAcceptedException.class,
            DuplicateFriendshipException.class
    })
    public ResponseEntity<Void> handleNoContent() {
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(OfferFriendshipNotFoundException.class)
    public ProblemDetail handleOfferFriendshipNotFound(OfferFriendshipNotFoundException ex) {
        return ProblemDetails.of(HttpStatus.NOT_FOUND, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_NOT_FOUND);
    }
}
