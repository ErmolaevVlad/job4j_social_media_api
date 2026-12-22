package ru.job4j.socialmediaapi.adapter;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;

import java.util.UUID;

@Component
@Profile("local")
public class LocalCurrentUserProvider implements CurrentUserProvider {

    private static final String BEARER_PREFIX = "Bearer ";
    private final UUID defaultUserId;

    public LocalCurrentUserProvider(@Value("${app.local.current-user-id}") UUID currentUserId) {
        this.defaultUserId = currentUserId;
    }

    @Override
    public UUID currentUserId() {
        var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            String header = request.getHeader("X-User-Id");
            if (header != null && !header.isBlank()) {
                return UUID.fromString(header);
            }

            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
                String token = authHeader.substring(BEARER_PREFIX.length()).trim();
                if (!token.isBlank()) {
                    return UUID.fromString(token);
                }
            }
        }
        return defaultUserId;
    }
}