package ru.job4j.socialmediaapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.job4j.socialmediaapi.controller.api.FriendshipDecisionsApi;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.controller.presenters.FriendshipDecisionPresenter;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;
import ru.job4j.socialmediaapi.service.OfferFriendshipService;

@RestController
@RequiredArgsConstructor
public class FriendshipDecisionController implements FriendshipDecisionsApi {
    private final OfferFriendshipService offerFriendshipService;
    private final CurrentUserProvider currentUserProvider;
    private final FriendshipDecisionPresenter friendshipDecisionPresenter;

    @Override
    public ResponseEntity<AcceptOfferFriendshipResponse> acceptOfferFriendship(
            DecideOfferFriendshipRequest request) {
        return offerFriendshipService.acceptOfferFriendship(request.getRequestId(), currentUserProvider.currentUserId())
                .map(friendshipDecisionPresenter::presentAcceptOfferFriendshipResponse)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Override
    public ResponseEntity<RejectOfferFriendshipsResponse> rejectOfferFriendships(
            DecideOfferFriendshipRequest request) {
        var result = offerFriendshipService.rejectOfferFriendship(request.getRequestId(), currentUserProvider.currentUserId());
        var response = friendshipDecisionPresenter.presentRejectOfferFriendshipResponse(result);
        return ResponseEntity.ok(response);
    }
}
