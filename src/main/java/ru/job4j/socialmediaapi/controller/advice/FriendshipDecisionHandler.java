package ru.job4j.socialmediaapi.controller.advice;

import jakarta.servlet.http.HttpServletRequest;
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
    public ProblemDetail handleFriendRequestActorMismatch(FriendRequestActorMismatchException ex, HttpServletRequest request) {
        return ProblemDetails.of(HttpStatus.FORBIDDEN, ex.getMessage(),
                ApiErrorCode.FRIEND_REQUEST_ACTOR_MISMATCH, request);
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyRejectedException.class
    })
    public ProblemDetail handleOfferAlreadyRejected(RuntimeException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_REJECTED,
                "reject_friend_request", request);
    }

    @ExceptionHandler({
            OfferFriendshipAlreadyAcceptedException.class,
    })
    public ProblemDetail handleOfferAlreadyAccepted(RuntimeException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_ACCEPTED,
                "reject_friend_request", request);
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
    public ProblemDetail handleOfferFriendshipNotFound(OfferFriendshipNotFoundException ex, HttpServletRequest request) {
        return ProblemDetails.of(HttpStatus.NOT_FOUND, ex.getMessage(), ApiErrorCode.FRIEND_REQUEST_NOT_FOUND, request);
    }

    private ProblemDetail problem(HttpStatus status,
                                  String detail,
                                  ApiErrorCode code,
                                  String operation,
                                  HttpServletRequest request) {
        LOG.atWarn()
                .addKeyValue("operation", operation)
                .addKeyValue("event", "friend_request_failed")
                .addKeyValue("result", status.name().toLowerCase())
                .addKeyValue("code", code.getValue())
                .log("friend_request_failed");
        return ProblemDetails.of(status, detail, code, request);
    }
}
