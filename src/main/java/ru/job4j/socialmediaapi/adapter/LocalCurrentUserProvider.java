package ru.job4j.socialmediaapi.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;

import java.util.UUID;

@Component
@Profile("local")
public class LocalCurrentUserProvider implements CurrentUserProvider {

    private final UUID currentUserId;

    public LocalCurrentUserProvider(@Value("${app.local.current-user-id}") UUID currentUserId) {
        this.currentUserId = currentUserId;
    }

    @Override
    public UUID currentUserId() {
        return currentUserId;
    }
}
