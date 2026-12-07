package ru.job4j.socialmediaapi.controller.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.dto.*;
import ru.job4j.socialmediaapi.repository.FriendshipRepository;
import ru.job4j.socialmediaapi.repository.FriendshipStatus;
import ru.job4j.socialmediaapi.repository.OfferFriendshipRepository;
import ru.job4j.socialmediaapi.repository.SubscriptionRepository;
import ru.job4j.socialmediaapi.service.OfferFriendshipService;
import ru.job4j.socialmediaapi.service.SubscriptionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.local.current-user-id=11111111-1111-1111-1111-111111111111")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@AutoConfigureTestRestTemplate
@AutoConfigureMockMvc
@ActiveProfiles("local")
class OfferFriendshipApiE2ETest extends BaseIntegrationTest {

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    OfferFriendshipRepository repository;

    @Autowired
    FriendshipRepository friendshipRepository;

    @Autowired
    OfferFriendshipService offerFriendshipService;

    @MockitoSpyBean
    SubscriptionService subscriptionService;

    @Test
    @DisplayName("Успех - создание и сохрание заявки в друзья")
    void whenCreateOfferFriendshipThenOfferIsSaved() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        var request = new CreateOfferFriendshipRequest()
                .fromUserId(fromUserId)
                .toUserId(toUserId);

        var response = restTemplate.postForEntity(
                "/api/friend-requests/create",
                request,
                CreateOfferFriendshipResponse.class
        );
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        var responseDto = response.getBody();
        var expected = new CreateOfferFriendshipResponse()
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .status(CreateOfferFriendshipResponse.StatusEnum.PENDING);

        assertThat(responseDto)
                .usingRecursiveComparison()
                .ignoringFields("id", "createdAt", "updatedAt")
                .isEqualTo(expected);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                response.getBody().getId()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.PENDING);

        var responseSubscriptions = subscriptionService.findSubscriptions(fromUserId);
        assertThat(responseSubscriptions.subscriptions())
                .hasSize(1)
                .extracting(SubscriptionRepository.UserInfo::follower_id)
                .containsExactly(toUserId);
    }

    @Test
    @DisplayName("Успех - принятие заявки в друзья, статус меняется на ACCEPTED")
    void whenAcceptOfferFriendshipThenStatusAccepted() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");

        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var acceptRequest = new AcceptOfferFriendshipRequest()
                .requestId(offerFriendship.id());
        var response = restTemplate.postForEntity(
                "/api/friend-requests/accept",
                acceptRequest,
                AcceptOfferFriendshipResponse.class,
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(AcceptOfferFriendshipResponse.StatusEnum.ACCEPTED);

        boolean isUser1First = fromUserId.toString().compareTo(toUserId.toString()) < 0;
        UUID firstUserId = isUser1First ? fromUserId : toUserId;
        UUID secondUserId = isUser1First ? toUserId : fromUserId;

        var expectedDto = new AcceptOfferFriendshipResponse()
                .fromUserId(firstUserId)
                .toUserId(secondUserId)
                .status(AcceptOfferFriendshipResponse.StatusEnum.ACCEPTED);

        assertThat(response.getBody())
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(expectedDto);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerFriendship.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);
    }

    @Test
    @DisplayName("Успех - отклонение заявки в друзья, статус меняется на REJECTED")
    void whenRejectOfferFriendshipThenStatusRejected() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var rejectRequest = new RejectOfferFriendshipsRequest()
                .requestId(offerFriendship.id());
        var response = restTemplate.postForEntity(
                "/api/friend-requests/reject",
                rejectRequest,
                RejectOfferFriendshipsResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(RejectOfferFriendshipsResponse.StatusEnum.REJECTED);

        var expectedDto = new RejectOfferFriendshipsResponse()
                .id(offerFriendship.id())
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .status(RejectOfferFriendshipsResponse.StatusEnum.REJECTED);

        assertThat(response.getBody())
                .usingRecursiveComparison()
                .isEqualTo(expectedDto);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerFriendship.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.REJECTED);
    }

    @Test
    @DisplayName("Успех - получение списка входящих заявок в друзья")
    void whenFindIncomingOfferFriendshipsThenReturnList() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var headers = new HttpHeaders();
        headers.set("X-User-Id", toUserId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friend-requests/incoming?page=1&limit=20",
                HttpMethod.GET,
                entity,
                FindIncomingOfferFriendshipsResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();

        var expectedItem = new FindIncomingOfferFriendshipsResponseRequestsInner()
                .id(offerFriendship.id())
                .username(fromUserId.toString());

        var expectedMeta = new FindIncomingOfferFriendshipsResponseMeta()
                .currentPage(1)
                .totalItems(1L)
                .totalPages(1);

        var expectedDto = new FindIncomingOfferFriendshipsResponse()
                .requests(java.util.List.of(expectedItem))
                .meta(expectedMeta);

        assertThat(response.getBody())
                .usingRecursiveComparison()
                .ignoringFields("requests.id", "requests.createdAt") // Игнорируем timestamp внутри списка
                .isEqualTo(expectedDto);
    }

    @Test
    @DisplayName("Успех - получение списка исходящих заявок в друзья")
    void whenFindOutgoingOfferFriendshipsThenReturnList() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var headers = new HttpHeaders();
        headers.set("X-User-Id", fromUserId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friend-requests/outgoing?page=1&limit=20",
                HttpMethod.GET,
                entity,
                FindOutgoingOfferFriendshipsResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();

        var expectedItem = new FindOutgoingOfferFriendshipsResponseRequestsInner()
                .id(offerFriendship.id())
                .username(toUserId.toString());

        var expectedMeta = new FindOutgoingOfferFriendshipsResponseMeta()
                .currentPage(1)
                .totalItems(1L)
                .totalPages(1);

        var expectedDto = new FindOutgoingOfferFriendshipsResponse()
                .requests(java.util.List.of(expectedItem))
                .meta(expectedMeta);

        assertThat(response.getBody())
                .usingRecursiveComparison()
                .ignoringFields("requests.id", "requests.createdAt")
                .isEqualTo(expectedDto);
    }

    @Test
    @DisplayName("Ошибка 400 - попытка создать заявку без toUserId")
    void whenCreateOfferWithoutToUserIdThenReturn400() {
        var request = new CreateOfferFriendshipRequest()
                .fromUserId(UUID.randomUUID());

        var response = restTemplate.postForEntity(
                "/api/friend-requests/create",
                request,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ApiErrorCode.VALIDATION_ERROR);
        assertThat(response.getBody().getViolations())
                .extracting(ApiErrorResponseViolationsInner::getField)
                .contains("toUserId");
    }

    @Test
    @DisplayName("Ошибка 409 - попытка создать заявку самому себе")
    void whenCreateOfferToMyselfThenReturn409() {
        var fromUserId = UUID.randomUUID();

        var request = new CreateOfferFriendshipRequest()
                .fromUserId(fromUserId)
                .toUserId(fromUserId);

        var response = restTemplate.postForEntity(
                "/api/friend-requests/create",
                request,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Ошибка 404 - принятие несуществующей заявки")
    void whenAcceptNonExistentOfferThenReturn404() {
        var acceptRequest = new AcceptOfferFriendshipRequest()
                .requestId(UUID.randomUUID());

        var response = restTemplate.postForEntity(
                "/api/friend-requests/accept",
                acceptRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Ошибка 409 - принятие уже отклоненной заявки")
    void whenAcceptAlreadyRejectedOfferThenReturn409() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        var rejectRequest = new RejectOfferFriendshipsRequest().requestId(offerFriendship.id());
        restTemplate.postForEntity(
                "/api/friend-requests/reject",
                rejectRequest,
                RejectOfferFriendshipsResponse.class);

        var acceptRequest = new AcceptOfferFriendshipRequest().requestId(offerFriendship.id());
        var response = restTemplate.postForEntity(
                "/api/friend-requests/accept",
                acceptRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Ошибка 204 - заявка уже существует")
    void whenOfferAlreadyCreatedThenReturn204() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();
        createOfferFriendship(fromUserId, toUserId);

        var duplicateRequest = new CreateOfferFriendshipRequest()
                .fromUserId(fromUserId)
                .toUserId(toUserId);
        var response = restTemplate.postForEntity(
                "/api/friend-requests/create",
                duplicateRequest,
                Void.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("Статус 204 - принятие встречной заявки, когда дружба уже создана")
    void whenAcceptMutualOfferAndFriendshipExistsThenReturn204() {
        var fromUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        var toUserId = UUID.fromString("22222222-2222-2222-2222-222222222222");

        var offerAtoB = createOfferFriendship(fromUserId, toUserId);
        var offerBtoA = createOfferFriendship(toUserId, fromUserId);
        var headers1 = new HttpHeaders();
        headers1.set("X-User-Id", toUserId.toString());
        var firstAccept = restTemplate.exchange(
                "/api/friend-requests/accept",
                HttpMethod.POST,
                new HttpEntity<>(new AcceptOfferFriendshipRequest().requestId(offerAtoB.id()), headers1),
                AcceptOfferFriendshipResponse.class
        );
        assertThat(firstAccept.getStatusCode()).isEqualTo(HttpStatus.OK);

        var headers2 = new HttpHeaders();
        headers2.set("X-User-Id", fromUserId.toString());
        var secondAccept = restTemplate.exchange(
                "/api/friend-requests/accept",
                HttpMethod.POST,
                new HttpEntity<>(new AcceptOfferFriendshipRequest().requestId(offerBtoA.id()), headers2),
                Void.class
        );
        assertThat(secondAccept.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerBtoA.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);
    }

    @Test
    @DisplayName("Ошибка 409 - попытка отклонить уже принятую заявку")
    void whenRejectAlreadyAcceptedOfferThenReturn409() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        var offerFriendship = createOfferFriendship(fromUserId, toUserId);

        restTemplate.postForEntity(
                "/api/friend-requests/accept",
                new AcceptOfferFriendshipRequest().requestId(offerFriendship.id()),
                AcceptOfferFriendshipResponse.class
        );

        var response = restTemplate.postForEntity(
                "/api/friend-requests/reject",
                new RejectOfferFriendshipsRequest().requestId(offerFriendship.id()),
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(
                offerFriendship.id()
        ));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);
    }

    @Test
    @DisplayName("Ошибка 404 - отклонение несуществующей заявки")
    void whenRejectNonExistentOfferThenReturn404() {
        var rejectRequest = new RejectOfferFriendshipsRequest()
                .requestId(UUID.randomUUID());

        var response = restTemplate.postForEntity(
                "/api/friend-requests/reject",
                rejectRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Ошибка 400 - валидация при принятии заявки с пустым requestId")
    void whenAcceptOfferWithNullIdThenReturn400() {
        var invalidRequest = new AcceptOfferFriendshipRequest()
                .requestId(null);

        var response = restTemplate.postForEntity(
                "/api/friend-requests/accept",
                invalidRequest,
                ApiErrorResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Ошибка 400 - валидация некорректных параметров пагинации")
    void whenFindIncomingWithInvalidPaginationThenReturn400() {
        var userId = UUID.fromString("fd9e3b80-9602-427f-87ec-5763c4afbcd8");
        var headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        var entity = new HttpEntity<>(headers);

        var response = restTemplate.exchange(
                "/api/friend-requests/incoming?page=0&limit=101",
                HttpMethod.GET,
                entity,
                FindIncomingOfferFriendships400Response.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Ошибка 400 - невалидный JSON должен вернуть MALFORMED_JSON ")
    void whenJsonIsMalformedThenReturn400() throws Exception {
        String malformedJson = "{ \"broken\": ";
        mockMvc.perform(post(OfferFriendshipApi.PATH_CREATE_OFFER_FRIENDSHIP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformedJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("MALFORMED_JSON"));

    }

    @Test
    @DisplayName("Возвращает 405 для неподдерживаемого HTTP-метода")
    void shouldReturn405WhenMethodIsNotAllowed() throws Exception {
        mockMvc.perform(get(OfferFriendshipApi.PATH_CREATE_OFFER_FRIENDSHIP))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists(HttpHeaders.ALLOW))
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")));
    }

    @Test
    @DisplayName("Откат транзакции - при ошибке создания подписки заявка в друзья не сохраняется")
    void whenSubscriptionFailsThenOfferFriendshipTransactionIsRolledBack() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();

        doThrow(new RuntimeException("Simulated DB failure during subscription"))
                .when(subscriptionService)
                .subscribeIfNotExists(eq(fromUserId), eq(toUserId), any());

        var serviceRequest = new CreateOfferFriendshipRequest(
                fromUserId,
                toUserId
        );

        assertThrows(
                RuntimeException.class,
                () -> offerFriendshipService.createOfferFriendship(serviceRequest)
        );

        var listOffers = repository.findOutgoingOfferFriendships(new OfferFriendshipRepository.FindOfferFriendshipsRequest(fromUserId));
        assertThat(listOffers.offers()).isNotNull();
        assertThat(listOffers.offers()).isEmpty();

        var listSubscriptions = subscriptionService.findSubscriptions(fromUserId);
        assertThat(listSubscriptions.subscriptions()).isNotNull();
        assertThat(listSubscriptions.subscriptions()).isEmpty();
    }

    @Test
    @DisplayName("Успех - создание заявки через сервис, принятие от получателя и проверка дружбы и подписок")
    void whenCreateAndAcceptOfferThenStatusFriendshipAndTwoSubscriptionsSaved() {
        var fromUserId = UUID.randomUUID();
        var toUserId = UUID.randomUUID();

        var createdOffer = offerFriendshipService.createOfferFriendship(
                new CreateOfferFriendshipRequest(fromUserId, toUserId)
        );

        var initialSubscriptions = subscriptionService.findSubscriptions(fromUserId).subscriptions();
        assertThat(initialSubscriptions).hasSize(1);
        var originalSubscriptionId = initialSubscriptions.getFirst().id();

        offerFriendshipService.acceptOfferFriendship(createdOffer.id(), toUserId);

        var dbOffer = repository.findById(new OfferFriendshipRepository.FindByIdRequest(createdOffer.id()));
        assertThat(dbOffer.status()).isEqualTo(FriendshipStatus.ACCEPTED);

        var fromUserFriendships = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(fromUserId)
        );
        assertThat(fromUserFriendships.friendships()).hasSize(1);
        var toUserFriendships = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(toUserId)
        );
        assertThat(toUserFriendships.friendships()).hasSize(1);

        var fromUserSubsAfter = subscriptionService.findSubscriptions(fromUserId).subscriptions();
        assertThat(fromUserSubsAfter).hasSize(1);
        assertThat(fromUserSubsAfter.getFirst().id()).isEqualTo(originalSubscriptionId);
        assertThat(fromUserSubsAfter.getFirst().follower_id()).isEqualTo(toUserId);

        var toUserSubsAfter = subscriptionService.findSubscriptions(toUserId).subscriptions();
        assertThat(toUserSubsAfter).hasSize(1);
        assertThat(toUserSubsAfter.getFirst().follower_id()).isEqualTo(fromUserId);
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
}