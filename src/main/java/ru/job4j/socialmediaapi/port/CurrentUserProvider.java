package ru.job4j.socialmediaapi.port;

import java.util.UUID;

public interface CurrentUserProvider {
    UUID currentUserId();
}
