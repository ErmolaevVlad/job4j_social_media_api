package ru.job4j.socialmediaapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;
import ru.job4j.socialmediaapi.repository.FeedRepository;

import java.util.UUID;

@Service
@Profile("local")
@RequiredArgsConstructor
public class FeedService {
    private final FeedRepository feedRepository;
    private final CurrentUserProvider currentUserProvider;

    public FeedRepository.FindFeedResponse getCurrentUserFeed(int page, int size) {
        UUID readerId = currentUserProvider.currentUserId();
        long offset = (long) page * size;
        return feedRepository.findUserFeed(new FeedRepository.FindFeedRequest(readerId, size, offset));
    }
}
