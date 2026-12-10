package ru.job4j.socialmediaapi.exception;

public class OfferFriendshipAlreadyAcceptedException extends DomainException {
    public OfferFriendshipAlreadyAcceptedException(String message) {
        super(message);
    }

    public OfferFriendshipAlreadyAcceptedException(String message, Throwable cause) {
        super(message, cause);
    }
}
