package ru.job4j.socialmediaapi.controller.api;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.exception.OfferFriendshipAlreadyAcceptedException;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.FriendshipStatus;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;
import ru.job4j.socialmediaapi.repository.SubscriptionRepository;
import ru.job4j.socialmediaapi.service.OfferFriendshipService;
import ru.job4j.socialmediaapi.service.SubscriptionService;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.local.current-user-id=11111111-1111-1111-1111-111111111111")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestRestTemplate
@AutoConfigureMockMvc
@ActiveProfiles("local")
@TestMethodOrder(MethodOrderer.Random.class)
class FriendshipDecisionApiE2ETest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    OfferFriendshipRepository repository;

    @Autowired
    OfferFriendshipService offerFriendshipService;

    @Autowired
    FriendshipRepository friendshipRepository;

    @Autowired
    SubscriptionService subscriptionService;

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    @DisplayName("Успех - принятие заявки в друзья, статус меняется на ACCEPTED")
    void whenAcceptOfferFriendshipThenStatusAccepted() throws Exception {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");

        var offerFriendship = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId));
        boolean isUser1First = fromUserId.toString().compareTo(toUserId.toString()) < 0;
        UUID firstUserId = isUser1First ? fromUserId : toUserId;
        UUID secondUserId = isUser1First ? toUserId : fromUserId;

        mockMvc.perform(post("/api/offer-friendships/accept")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"requestId": "%s"}
                        """.formatted(offerFriendship.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.fromUserId").value(firstUserId.toString()))
                .andExpect(jsonPath("$.toUserId").value(secondUserId.toString()))
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerFriendship.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);
    }

    @Test
    @DisplayName("Успех - отклонение заявки в друзья, статус меняется на REJECTED")
    void whenRejectOfferFriendshipThenStatusRejected() throws Exception {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-7777-1111-1111-111111111111");
        var offerFriendship = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId)
        );
        var initialSubscriptions = subscriptionService.findSubscriptions(fromUserId).subscriptions();
        assertThat(initialSubscriptions).hasSize(1);
        var originalSubscriptionId = initialSubscriptions.getFirst().id();
        mockMvc.perform(post("/api/offer-friendships/reject")
                        .header("X-User-Id", toUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"requestId": "%s"}
                            """.formatted(offerFriendship.id())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(offerFriendship.id().toString()))
                .andExpect(jsonPath("$.fromUserId").value(fromUserId.toString()))
                .andExpect(jsonPath("$.toUserId").value(toUserId.toString()))
                .andExpect(jsonPath("$.status").value("REJECTED"));

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerFriendship.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.REJECTED);
        var fromUserFriendships = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(fromUserId)
        );
        assertThat(fromUserFriendships.friendships()).hasSize(0);

        var toUserFriendships = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(toUserId)
        );
        assertThat(toUserFriendships.friendships()).hasSize(0);

        var fromUserSubsAfter = subscriptionService.findSubscriptions(fromUserId).subscriptions();
        assertThat(fromUserSubsAfter).hasSize(1);
        assertThat(fromUserSubsAfter.getFirst().id()).isEqualTo(originalSubscriptionId);
        assertThat(fromUserSubsAfter.getFirst().userId()).isEqualTo(toUserId);
    }

    @Test
    @DisplayName("Ошибка 404 - принятие несуществующей заявки")
    void whenAcceptNonExistentOfferThenReturn404() {
        var acceptRequest = new DecideOfferFriendshipRequest()
                .requestId(UUID.randomUUID());

        var response = restTemplate.postForEntity(
                "/api/offer-friendships/accept",
                acceptRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Ошибка 409 - принятие уже отклоненной заявки")
    void whenAcceptAlreadyRejectedOfferThenReturn409() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var rejectRequest = new DecideOfferFriendshipRequest().requestId(offerFriendship.id());
        restTemplate.postForEntity(
                "/api/offer-friendships/reject",
                rejectRequest,
                RejectOfferFriendshipsResponse.class);

        var acceptRequest = new DecideOfferFriendshipRequest().requestId(offerFriendship.id());
        var response = restTemplate.postForEntity(
                "/api/offer-friendships/accept",
                acceptRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Ошибка - попытка отклонить уже принятую заявку")
    void whenRejectAlreadyAcceptedOfferThenThrowException() {

        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("33333333-3333-3333-3333-333333333333");

        var offerFriendship = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId));
        var offerFriendshipId = new DecideOfferFriendshipRequest(offerFriendship.id());
        offerFriendshipService.acceptOfferFriendship(offerFriendshipId, toUserId);

        assertThatThrownBy(() -> offerFriendshipService.rejectOfferFriendship(
                offerFriendshipId,
                        toUserId))
                .isInstanceOf(OfferFriendshipAlreadyAcceptedException.class);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(offerFriendship.id()));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);

        var fromUserFriendships = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(fromUserId)
        );
        assertThat(fromUserFriendships.friendships())
                .extracting(FriendshipRepository.FriendshipInfo::friendId)
                .containsExactly(toUserId);

        var fromUserSubscription = subscriptionService.findSubscriptions(fromUserId).subscriptions();
        assertThat(fromUserSubscription)
                .extracting(SubscriptionRepository.UserInfo::userId)
                        .containsExactly(toUserId);
        var toUserSubscription = subscriptionService.findSubscriptions(toUserId).subscriptions();
        assertThat(toUserSubscription)
                .extracting(SubscriptionRepository.UserInfo::userId)
                .containsExactly(fromUserId);
    }

    @Test
    @DisplayName("Ошибка 404 - отклонение несуществующей заявки")
    void whenRejectNonExistentOfferThenReturn404() {
        var rejectRequest = new DecideOfferFriendshipRequest()
                .requestId(UUID.randomUUID());

        var response = restTemplate.postForEntity(
                "/api/offer-friendships/reject",
                rejectRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Ошибка 400 - валидация при принятии заявки с пустым requestId")
    void whenAcceptOfferWithNullIdThenReturn400() {
        var invalidRequest = new DecideOfferFriendshipRequest()
                .requestId(null);

        var response = restTemplate.postForEntity(
                "/api/offer-friendships/accept",
                invalidRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Успех - повторное принятие заявки возвращает 204 и не меняет заявку, дружбу и подписки")
    void whenAcceptAlreadyAcceptedOfferFriendshipThenNoContentAndStateUnchanged() throws Exception {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-9999-1111-1111-111111111111");

        var offerFriendship = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId));

        String requestBody = """
                {"requestId": "%s"}
                """.formatted(offerFriendship.id());
        mockMvc.perform(post("/api/offer-friendships/accept")
                        .header("X-User-Id", toUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        var stateBefore = captureState(offerFriendship.id(), fromUserId, toUserId);
        assertThat(stateBefore.offer().status()).isEqualTo(FriendshipStatus.ACCEPTED);
        assertThat(stateBefore.fromFriendships())
                .extracting(FriendshipRepository.FriendshipInfo::friendId)
                .containsExactly(toUserId);
        assertThat(stateBefore.toFriendships())
                .extracting(FriendshipRepository.FriendshipInfo::friendId)
                .containsExactly(fromUserId);
        assertThat(stateBefore.fromSubs())
                .extracting(SubscriptionRepository.UserInfo::userId)
                .containsExactly(toUserId);
        assertThat(stateBefore.toSubs())
                .extracting(SubscriptionRepository.UserInfo::userId)
                .containsExactly(fromUserId);

        mockMvc.perform(post("/api/offer-friendships/accept")
                        .header("X-User-Id", toUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNoContent());

        var stateAfter = captureState(offerFriendship.id(), fromUserId, toUserId);
        assertThat(stateAfter).isEqualTo(stateBefore);
    }

    @Test
    @DisplayName("Успех - повторное отклонение заявки возвращает 204 и не меняет заявку и подписку")
    void whenRejectAlreadyRejectedOfferFriendshipThenNoContentAndStateUnchanged() throws Exception {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-7777-7777-1111-111111111111");

        var offerFriendship = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId));

        String requestBody = """
            {"requestId": "%s"}
            """.formatted(offerFriendship.id());
        mockMvc.perform(post("/api/offer-friendships/reject")
                        .header("X-User-Id", toUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());

        var stateBefore = captureState(offerFriendship.id(), fromUserId, toUserId);
        assertThat(stateBefore.offer().status()).isEqualTo(FriendshipStatus.REJECTED);
        assertThat(stateBefore.fromFriendships()).isEmpty();
        assertThat(stateBefore.toFriendships()).isEmpty();
        assertThat(stateBefore.fromSubs())
                .extracting(SubscriptionRepository.UserInfo::userId)
                .containsExactly(toUserId);
        assertThat(stateBefore.toSubs()).isEmpty();

        mockMvc.perform(post("/api/offer-friendships/reject")
                        .header("X-User-Id", toUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNoContent());

        var stateAfter = captureState(offerFriendship.id(), fromUserId, toUserId);
        assertThat(stateAfter).isEqualTo(stateBefore);
    }

    private OfferFriendshipRepository.CreateOfferFriendshipResponse createOfferFriendship(UUID fromUserId, UUID toUserId) {

        OfferFriendshipRepository.CreateOfferFriendshipRequest request = new OfferFriendshipRepository.CreateOfferFriendshipRequest(
                fromUserId,
                toUserId,
                FriendshipStatus.PENDING,
                Instant.now(),
                Instant.now()
        );
        return repository.createOfferFriendship(request);
    }

    private FriendshipState captureState(UUID offerId, UUID fromUserId, UUID toUserId) {
        return new FriendshipState(
                repository.findById(new OfferFriendshipRepository.FindByIdRequest(offerId)),
                friendshipRepository.findFriendships(new FriendshipRepository.FindFriendshipsRequest(fromUserId)).friendships(),
                friendshipRepository.findFriendships(new FriendshipRepository.FindFriendshipsRequest(toUserId)).friendships(),
                subscriptionService.findSubscriptions(fromUserId).subscriptions(),
                subscriptionService.findSubscriptions(toUserId).subscriptions()
        );
    }

    private record FriendshipState(
            OfferFriendshipRepository.FindByIdResponse offer,
            List<FriendshipRepository.FriendshipInfo> fromFriendships,
            List<FriendshipRepository.FriendshipInfo> toFriendships,
            List<SubscriptionRepository.UserInfo> fromSubs,
            List<SubscriptionRepository.UserInfo> toSubs
    ) {
    }
}