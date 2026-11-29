package ru.job4j.socialmediaapi.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendshipRepository {

    Optional<CreateFriendshipResponse> createFriendship(CreateFriendshipRequest requestCreate);

    FindFriendshipsResponse findFriendships(FindFriendshipsRequest request);

    void deleteFriendship(DeleteFriendshipRequest request);

    record CreateFriendshipRequest(
            UUID firstUserId,
            UUID secondUserId,
            UUID offerFriendshipId,
            Instant createdAt
    ) {
    }

    record CreateFriendshipResponse(
            UUID id,
            UUID firstUserId,
            UUID secondUserId,
            UUID offerFriendshipId,
            Instant createdAt
    ) {
    }

    record FindFriendshipsRequest(
            UUID userId
    ) {
    }

    record FindFriendshipsResponse(
            List<FriendshipInfo> friendships
    ) {
    }

    record DeleteFriendshipRequest(
            UUID firstUserId,
            UUID secondUserId
    ) {
    }

    record FriendshipInfo(
            UUID friendId,
            Instant createdAt
    ) {
    }
}