package ru.job4j.socialmediaapi.controller.api;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.FriendshipStatus;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;
import ru.job4j.socialmediaapi.repository.SubscriptionRepository;
import ru.job4j.socialmediaapi.service.SubscriptionService;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Disabled
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("local")
class FriendshipsApiE2ETest extends BaseIntegrationTest {

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    private FriendshipRepository friendshipRepository;

    @Autowired
    private OfferFriendshipRepository offerFriendshipRepository;

    @Autowired
    private SubscriptionService subscriptionService;

    @Test
    @DisplayName("Успех - получение списка друзей")
    void whenFindFriendshipsThenReturnList() {
        var fromUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        var toUserId =  UUID.fromString("22222222-2222-2222-2222-222222222222");
        createFriendshipBetween(fromUserId, toUserId);

        var headers = new HttpHeaders();
        headers.set("X-User-Id", fromUserId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friends/friends?page=1&limit=20",
                HttpMethod.GET,
                entity,
                FindFriendshipsResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();

        var expectedFriend = new FindFriendshipsResponseFriendsInner()
                .id(toUserId)
                .username(toUserId.toString());

        var expectedMeta = new FindFriendshipsResponseMeta()
                .currentPage(1)
                .totalItems(1L)
                .totalPages(1);

        var expectedDto = new FindFriendshipsResponse()
                .friends(List.of(expectedFriend))
                .meta(expectedMeta);

        assertThat(response.getBody())
                .usingRecursiveComparison()
                .ignoringFields("friends.id", "friends.friendsSince")
                .isEqualTo(expectedDto);
    }

    @Test
    @DisplayName("Успех - удаление пользователя из друзей.")
    void whenDeleteFriendshipThenReturn204AndRemoveFromDb() {
        var fromUserId = UUID.fromString("11111111-7777-3333-2222-111111111111");
        var toUserId =  UUID.randomUUID();
        var offerId = createFriendshipBetween(fromUserId, toUserId);
        var headers = new HttpHeaders();
        headers.set("X-User-Id", fromUserId.toString());
        var entity = new HttpEntity<>(headers);
        var responseDelete = restTemplate.exchange(
                "/api/friends/{friendId}",
                HttpMethod.DELETE,
                entity,
                Void.class,
                toUserId
        );
        assertThat(responseDelete.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(responseDelete.getBody()).isNull();

        var friendship = friendshipRepository.findFriendships(new FriendshipRepository.FindFriendshipsRequest(fromUserId));
        assertThat(friendship.friendships()).hasSize(0);

        var offerAfterDelete = offerFriendshipRepository.findById(new OfferFriendshipRepository.FindByIdRequest(offerId));
        assertThat(offerAfterDelete.status()).isEqualTo(FriendshipStatus.ACCEPTED);

        var actorSubscriptions = subscriptionService.findSubscriptions(fromUserId);
        assertThat(actorSubscriptions.subscriptions()).isEmpty();
        var reverseSubscriptions = subscriptionService.findSubscriptions(toUserId);
        assertThat(reverseSubscriptions.subscriptions())
                .extracting(SubscriptionRepository.UserInfo::userId)
                .containsExactly(fromUserId);

        var requestDuplicate = new CreateOfferFriendshipRequest()
                .fromUserId(fromUserId)
                .toUserId(toUserId);
        var responseCreateDuplicate = restTemplate.postForEntity(
                "/api/offer-friendships/create",
                requestDuplicate,
                CreateOfferFriendshipResponse.class
        );
        assertThat(responseCreateDuplicate.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @DisplayName("Ошибка 404 - попытка удалить пользователя, которого нет в друзьях")
    void whenDeleteNonExistentFriendThenReturn404() {
        var userId = UUID.randomUUID();
        var randomFriendId = UUID.randomUUID();

        var headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friends/{friendId}",
                HttpMethod.DELETE,
                entity,
                ApiErrorResponse.class,
                randomFriendId
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Ошибка 400 - передан невалидный UUID при удалении друга")
    void whenDeleteFriendWithInvalidUuidThenReturn400() {
        var userId = UUID.randomUUID();

        var headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friends/{friendId}",
                HttpMethod.DELETE,
                entity,
                ApiErrorResponse.class,
                "invalid-uuid-format"
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Ошибка 400 - некорректные параметры пагинации при поиске друзей")
    void whenFindFriendshipsWithInvalidPaginationThenReturn400() {
        var userId = UUID.randomUUID();

        var headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friends/friends?page=0&limit=101",
                HttpMethod.GET,
                entity,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private UUID createFriendshipBetween(UUID fromUserId, UUID toUserId) {
        var request = new CreateOfferFriendshipRequest()
                .fromUserId(fromUserId)
                .toUserId(toUserId);

        var responseCreate = restTemplate.postForEntity(
                "/api/offer-friendships/create",
                request,
                CreateOfferFriendshipResponse.class
        );
        assertThat(responseCreate.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(responseCreate.getBody()).isNotNull();

        var acceptRequest = new DecideOfferFriendshipRequest()
                .requestId(responseCreate.getBody().getId());
        var headers = new HttpHeaders();
        headers.set("X-User-Id", toUserId.toString());
        var responseAccept = restTemplate.exchange(
                "/api/offer-friendships/accept",
                HttpMethod.POST,
                new HttpEntity<>(acceptRequest, headers),
                AcceptOfferFriendshipResponse.class
        );
        assertThat(responseAccept.getStatusCode()).isEqualTo(HttpStatus.OK);
        return responseCreate.getBody().getId();
    }
}