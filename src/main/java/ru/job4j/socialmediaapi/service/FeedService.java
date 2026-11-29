package ru.job4j.socialmediaapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;
import ru.job4j.socialmediaapi.repository.FeedRepository;

import java.util.UUID;

@Service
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
