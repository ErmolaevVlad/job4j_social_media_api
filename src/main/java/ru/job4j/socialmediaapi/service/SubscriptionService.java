package ru.job4j.socialmediaapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.repository.SubscriptionRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {
    private final SubscriptionRepository subscriptionRepository;

    @Transactional
    public void createFollower(UUID follower, UUID targetUserId) {
        SubscriptionRepository.CreateFollowerRequest createFollowerRequest = new SubscriptionRepository.CreateFollowerRequest(
                UUID.randomUUID(),
                follower,
                targetUserId,
                Instant.now()
        );
        subscriptionRepository.createFollowerIfNotExists(createFollowerRequest);
    }

    @Transactional
    public void deleteSubscription(UUID follower, UUID targetUserId) {
        var request = new SubscriptionRepository.DeleteSubscriptionRequest(follower, targetUserId);
        subscriptionRepository.deleteSubscription(request);
    }

    @Transactional(readOnly = true)
    public SubscriptionRepository.FindFollowersResponse findFollowers(UUID userId) {
        return subscriptionRepository.findFollowers(new SubscriptionRepository.FindUserRequest(userId));
    }

    @Transactional(readOnly = true)
    public SubscriptionRepository.FindSubscriptionsResponse findSubscriptions(UUID userId) {
        return subscriptionRepository.findSubscriptions(new SubscriptionRepository.FindUserRequest(userId));
    }

    public void subscribeIfNotExists(UUID followerId, UUID followedId, Instant createdAt) {
        var request = new SubscriptionRepository.CreateFollowerRequest(
                UUID.randomUUID(),
                followerId,
                followedId,
                createdAt
        );
        subscriptionRepository.createFollowerIfNotExists(request);
    }
}