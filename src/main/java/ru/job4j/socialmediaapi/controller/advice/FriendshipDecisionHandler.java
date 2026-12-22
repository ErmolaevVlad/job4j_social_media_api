package ru.job4j.socialmediaapi.controller.advice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private static final Logger LOG = LoggerFactory.getLogger(FriendshipDecisionHandler.class);

    @ExceptionHandler(FriendRequestActorMismatchException.class)
    public ProblemDetail handleFriendRequestActorMismatch(FriendRequestActorMismatchException ex) {
        return ProblemDetails.of(HttpStatus.FORBIDDEN, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_ACTOR_MISMATCH);
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyRejectedException.class
    })
    public ProblemDetail handleOfferAlreadyRejected(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_REJECTED, "reject_friend_request");
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyAcceptedException.class,
    })
    public ProblemDetail handleOfferAlreadyAccepted(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_ACCEPTED, "reject_friend_request");
    }

    @ExceptionHandler({
            DuplicateFriendshipRequestException.class,
            DuplicateFriendshipException.class,
            OfferFriendshipAlreadyProcessedException.class
    })
    public ResponseEntity<Void> handleNoContent() {
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(OfferFriendshipNotFoundException.class)
    public ProblemDetail handleOfferFriendshipNotFound(OfferFriendshipNotFoundException ex) {
        return ProblemDetails.of(HttpStatus.NOT_FOUND, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_NOT_FOUND);
    }

    private ProblemDetail problem(HttpStatus status,
                                  String detail,
                                  ApiErrorCode code,
                                  String operation) {
        LOG.atWarn()
                .addKeyValue("operation", operation)
                .addKeyValue("event", "friend_request_failed")
                .addKeyValue("result", status.name().toLowerCase())
                .addKeyValue("code", code.getValue())
                .log("friend_request_failed");
        return ProblemDetails.of(status, detail, code);
    }
}
