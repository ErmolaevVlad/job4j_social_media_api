package ru.job4j.socialmediaapi.controller.presenters;

import org.springframework.stereotype.Component;
import ru.job4j.socialmediaapi.controller.dto.AcceptOfferFriendshipResponse;
import ru.job4j.socialmediaapi.controller.dto.RejectOfferFriendshipsResponse;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;

@Component
public class FriendshipDecisionPresenter {

    public AcceptOfferFriendshipResponse presentAcceptOfferFriendshipResponse(
            FriendshipRepository.CreateFriendshipResponse source) {
        return new AcceptOfferFriendshipResponse()
                .id(source.id())
                .fromUserId(source.firstUserId())
                .toUserId(source.secondUserId())
                .status(AcceptOfferFriendshipResponse.StatusEnum.ACCEPTED);
    }

    public RejectOfferFriendshipsResponse presentRejectOfferFriendshipResponse(
            OfferFriendshipRepository.FindByIdResponse source) {
        return new RejectOfferFriendshipsResponse()
                .id(source.offerFriendshipId())
                .fromUserId(source.fromUserId())
                .toUserId(source.toUserId())
                .status(RejectOfferFriendshipsResponse.StatusEnum.REJECTED);
    }
}
