package ru.job4j.socialmediaapi.exception;

public class PostNotFoundException extends DomainException {
    public PostNotFoundException(String message) {
        super(message);
    }
}
