package ru.job4j.socialmediaapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.exception.FriendNotFoundException;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FriendshipService {
    private final FriendshipRepository friendshipRepository;
    private final SubscriptionService subscriptionService;

    @Transactional
    public FriendshipRepository.FindFriendshipsResponse findFriendships(UUID userId) {
        FriendshipRepository.FindFriendshipsRequest findFriendshipsRequest = new FriendshipRepository.FindFriendshipsRequest(
                userId
        );
        return friendshipRepository.findFriendships(findFriendshipsRequest);
    }

    @Transactional
    public void deleteFriendship(UUID actorId, UUID friendId) {
        boolean isFirstSmaller = actorId.toString().compareTo(friendId.toString()) < 0;
        UUID firstUserId = isFirstSmaller ? actorId : friendId;
        UUID secondUserId = isFirstSmaller ? friendId : actorId;
        FriendshipRepository.DeleteFriendshipRequest deleteFriendshipRequest = new FriendshipRepository.DeleteFriendshipRequest(
                firstUserId,
                secondUserId
        );
        int rowsAffected = friendshipRepository.deleteFriendship(deleteFriendshipRequest);
        if (rowsAffected != 1) {
            throw new FriendNotFoundException("User not found in the friends list");
        }
        subscriptionService.deleteSubscription(actorId, friendId);
    }
}