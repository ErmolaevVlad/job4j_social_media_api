package ru.job4j.socialmediaapi.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OfferFriendshipRepository {
    CreateOfferFriendshipResponse createOfferFriendship(
            CreateOfferFriendshipRequest request
    );

    FindIncomingOfferFriendshipsResponse findIncomingOfferFriendships(
            FindOfferFriendshipsRequest request
    );

    FindOutgoingOfferFriendshipsResponse findOutgoingOfferFriendships(
            FindOfferFriendshipsRequest request
    );

    FindByIdResponse findById(FindByIdRequest request);

    boolean updateStatusOfferFriendship(UUID id, FriendshipStatus status);

    record CreateOfferFriendshipRequest(
            UUID fromUserId,
            UUID toUserId,
            FriendshipStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    record CreateOfferFriendshipResponse(
            UUID id,
            UUID fromUserId,
            UUID toUserId,
            FriendshipStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    record FindOfferFriendshipsRequest(
            UUID userId
    ) {
    }

    record FindIncomingOfferFriendshipsResponse(
            List<OfferInfo> offers
    ) {
    }

    record FindOutgoingOfferFriendshipsResponse(
            List<OfferInfo> offers
    ) {
    }

    record OfferInfo(
            UUID userId,
            Instant createdAt
    ) {
    }

    record FindByIdRequest(
            UUID OfferFriendshipId
    ) {
    }

    record FindByIdResponse(
            UUID OfferFriendshipId,
            UUID fromUserId,
            UUID toUserId,
            FriendshipStatus status
    ) {
    }
}
