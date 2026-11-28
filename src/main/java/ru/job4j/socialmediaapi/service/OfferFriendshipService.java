package ru.job4j.socialmediaapi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.exception.*;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.FriendshipStatus;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class OfferFriendshipService {
    private final OfferFriendshipRepository offerFriendshipRepository;
    private final FriendshipRepository friendshipRepository;

    public OfferFriendshipService(OfferFriendshipRepository offerFriendshipRepository, FriendshipRepository friendshipRepository) {
        this.offerFriendshipRepository = offerFriendshipRepository;
        this.friendshipRepository = friendshipRepository;
    }

    @Transactional
    public OfferFriendshipRepository.CreateOfferFriendshipResponse createOfferFriendship(CreateOfferFriendshipRequest apiRequest) {

        var createOfferFriendshipRequest =
                new OfferFriendshipRepository.CreateOfferFriendshipRequest(
                    apiRequest.getFromUserId(),
                    apiRequest.getToUserId(),
                    FriendshipStatus.PENDING,
                    Instant.now(),
                    Instant.now()
        );

        return offerFriendshipRepository.createOfferFriendship(createOfferFriendshipRequest);
    }

    @Transactional
    public Optional<FriendshipRepository.CreateFriendshipResponse> acceptOfferFriendship(AcceptOfferFriendshipRequest apiRequest) {
        var offerFriendship = offerFriendshipRepository.findById(
                new OfferFriendshipRepository.FindByIdRequest(apiRequest.getRequestId()));
        if (offerFriendship.status() == FriendshipStatus.ACCEPTED) {
            throw new OfferFriendshipAlreadyAcceptException("Friendship request has already been accept");
        } else if (offerFriendship.status() == FriendshipStatus.REJECTED) {
            throw new OfferFriendshipAlreadyRejectedException("Friendship request has already been reject");
        }
        UUID user1 = offerFriendship.fromUserId();
        UUID user2 = offerFriendship.toUserId();

        boolean isUser1First = user1.toString().compareTo(user2.toString()) < 0;
        UUID firstUserId = isUser1First ? user1 : user2;
        UUID secondUserId = isUser1First ? user2 : user1;

        var createFriendshipRequest =
                new FriendshipRepository.CreateFriendshipRequest(
                        firstUserId,
                        secondUserId,
                        offerFriendship.OfferFriendshipId(),
                        Instant.now()
                );
        var accept = offerFriendshipRepository.updateStatusOfferFriendship(offerFriendship.OfferFriendshipId(),
                FriendshipStatus.ACCEPTED);
        if (!accept) {
            throw new OfferFriendshipAlreadyProcessedException("Friendship request has already been processed");
        }
        return friendshipRepository.createFriendship(createFriendshipRequest);
    }

    @Transactional
    public OfferFriendshipRepository.FindByIdResponse rejectOfferFriendship(RejectOfferFriendshipsRequest apiRequest) {
        var offerFriendship = offerFriendshipRepository.findById(
                new OfferFriendshipRepository.FindByIdRequest(apiRequest.getRequestId()));
        if (offerFriendship.status() != FriendshipStatus.PENDING) {
            throw new OfferFriendshipAlreadyProcessedException("Friendship request has already been processed");
        }

        offerFriendshipRepository.updateStatusOfferFriendship(offerFriendship.OfferFriendshipId(),
                FriendshipStatus.REJECTED);

        return offerFriendship;
    }

    @Transactional(readOnly = true)
    public OfferFriendshipRepository.FindIncomingOfferFriendshipsResponse findIncomingOfferFriendship(UUID userId) {
        OfferFriendshipRepository.FindOfferFriendshipsRequest findOfferFriendshipsRequest =
                new OfferFriendshipRepository.FindOfferFriendshipsRequest(
                        userId
                );
        return offerFriendshipRepository.findIncomingOfferFriendships(findOfferFriendshipsRequest);
    }

    @Transactional(readOnly = true)
    public OfferFriendshipRepository.FindOutgoingOfferFriendshipsResponse findOutgoingOfferFriendship(UUID userId) {
        OfferFriendshipRepository.FindOfferFriendshipsRequest findOfferFriendshipsRequest =
                new OfferFriendshipRepository.FindOfferFriendshipsRequest(
                        userId
                );
        return offerFriendshipRepository.findOutgoingOfferFriendships(findOfferFriendshipsRequest);
    }
}