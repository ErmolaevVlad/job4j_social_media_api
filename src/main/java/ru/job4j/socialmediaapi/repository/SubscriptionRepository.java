package ru.job4j.socialmediaapi.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SubscriptionRepository {

    void createFollowerIfNotExists(CreateFollowerRequest requestCreate);

    FindFollowersResponse findFollowers(FindUserRequest request);

    FindSubscriptionsResponse findSubscriptions(FindUserRequest request);

    CreateFollowerResponse createFollower(CreateFollowerRequest requestCreate);

    void deleteSubscription(DeleteSubscriptionRequest requestDelete);

    record CreateFollowerRequest(
            UUID id,
            UUID follower_id,
            UUID followed_id,
            Instant createdAt
    ) {
    }

    record CreateFollowerResponse(
            UUID id,
            UUID follower_id,
            UUID followed_id,
            Instant createdAt
    ) {
    }

    record FindUserRequest(
            UUID userId
    ) {
    }

    record FindFollowersResponse(
            List<UserInfo> followers
    ) {
    }

    record UserInfo(
            UUID id,
            UUID follower_id,
            Instant createdAt
    ) {
    }

    record FindSubscriptionsResponse(
            List<UserInfo> subscriptions
    ) {
    }

    record DeleteSubscriptionRequest(
            UUID follower_id,
            UUID followed_id
    ) {
    }
}
