package ru.job4j.socialmediaapi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.exception.*;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.FriendshipStatus;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
public class OfferFriendshipService {
    private final OfferFriendshipRepository offerFriendshipRepository;
    private final FriendshipRepository friendshipRepository;
    private final SubscriptionService subscriptionService;

    public OfferFriendshipService(OfferFriendshipRepository offerFriendshipRepository, FriendshipRepository friendshipRepository, SubscriptionService subscriptionService) {
        this.offerFriendshipRepository = offerFriendshipRepository;
        this.friendshipRepository = friendshipRepository;
        this.subscriptionService = subscriptionService;
    }

    @Transactional
    public OfferFriendshipRepository.CreateOfferFriendshipResponse createOfferFriendship(CreateOfferFriendshipRequest apiRequest) {

        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var createOfferFriendshipRequest =
                new OfferFriendshipRepository.CreateOfferFriendshipRequest(
                    apiRequest.getFromUserId(),
                    apiRequest.getToUserId(),
                    FriendshipStatus.PENDING,
                    now,
                    now
        );

        var response = offerFriendshipRepository.createOfferFriendship(createOfferFriendshipRequest);

        subscriptionService.subscribeIfNotExists(
                apiRequest.getFromUserId(),
                apiRequest.getToUserId(),
                now
        );
        return response;
    }

    @Transactional
    public Optional<FriendshipRepository.CreateFriendshipResponse> acceptOfferFriendship(UUID requestId, UUID actorId) {
        var updated = offerFriendshipRepository.updateStatusOfferFriendship(requestId,
                actorId, FriendshipStatus.ACCEPTED);
        if (!updated) {
            DomainException failure = decisionFailure(requestId, actorId);
            if (failure instanceof OfferFriendshipAlreadyAcceptedException) {
                throw new OfferFriendshipAlreadyProcessedException("Friendship request has already been accepted");
            }
            throw failure;
        }
        var offerFriendship = offerFriendshipRepository.findById(
                new OfferFriendshipRepository.FindByIdRequest(requestId));

        UUID user1 = offerFriendship.fromUserId();
        UUID user2 = offerFriendship.toUserId();

        boolean isUser1First = user1.toString().compareTo(user2.toString()) < 0;
        UUID firstUserId = isUser1First ? user1 : user2;
        UUID secondUserId = isUser1First ? user2 : user1;

        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var createFriendshipRequest =
                new FriendshipRepository.CreateFriendshipRequest(
                        firstUserId,
                        secondUserId,
                        offerFriendship.offerFriendshipId(),
                        now
                );

        var response = friendshipRepository.createFriendship(createFriendshipRequest);
        subscriptionService.subscribeIfNotExists(user1, user2, now);
        subscriptionService.subscribeIfNotExists(user2, user1, now);
        return response;
    }

    @Transactional
    public OfferFriendshipRepository.FindByIdResponse rejectOfferFriendship(UUID requestId, UUID actorId) {

        var reject = offerFriendshipRepository.updateStatusOfferFriendship(requestId, actorId,
                FriendshipStatus.REJECTED);
        if (!reject) {
            DomainException failure = decisionFailure(requestId, actorId);
            if (failure instanceof OfferFriendshipAlreadyRejectedException) {
                throw new OfferFriendshipAlreadyProcessedException("Friendship request has already been rejected");
            }
            throw failure;
        }
        return offerFriendshipRepository.findById(
                new OfferFriendshipRepository.FindByIdRequest(requestId));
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

    private DomainException decisionFailure(UUID requestId, UUID actorId) {
        var offerFriendship = offerFriendshipRepository.findById(
                new OfferFriendshipRepository.FindByIdRequest(requestId));
        if (!offerFriendship.toUserId().equals(actorId)) {
            throw new FriendRequestActorMismatchException("User %s cannot process friendship request addressed to %s"
                    .formatted(actorId, offerFriendship.toUserId()));
        }
        return switch (offerFriendship.status()) {
            case ACCEPTED -> new OfferFriendshipAlreadyAcceptedException(
                    "Friendship request has already been accepted");
            case REJECTED -> new OfferFriendshipAlreadyRejectedException(
                    "Friendship request has already been rejected");
            case PENDING -> throw new IllegalStateException("Unexpected PENDING status during decision failure for request");
        };
    }
}