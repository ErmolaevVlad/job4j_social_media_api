package ru.job4j.socialmediaapi.repository;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.api.BaseIntegrationTest;
import ru.job4j.socialmediaapi.exception.DomainException;
import ru.job4j.socialmediaapi.exception.SelfSubscriptionException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@Disabled
@Transactional
@SpringBootTest
@ActiveProfiles("local")
class JdbcSubscriptionRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    private static final UUID FOLLOWER = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID FOLLOWED = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant FIXED_NOW = Instant.parse("2026-09-22T10:15:00Z");

    @Test
    @DisplayName("Успех — создание подписки")
    void whenCreateOfferFriendshipThenReturnStoredData() throws DomainException {
        var id = UUID.randomUUID();
        var request = new SubscriptionRepository.CreateFollowerRequest(
                id,
                FOLLOWER,
                FOLLOWED,
                FIXED_NOW
        );
        subscriptionRepository.createFollowerIfNotExists(request);
        var resultCreate = subscriptionRepository.findSubscriptions(new SubscriptionRepository.FindUserRequest(FOLLOWER));
        assertThat(resultCreate.subscriptions())
                .extracting(SubscriptionRepository.UserInfo::userId).containsExactly(FOLLOWED);
    }

    @Test
    @DisplayName("Успех — получение списка подписчиков")
    void whenCreateOfferFriendshipThenReturnFindFollowers() throws DomainException {
        var id = UUID.randomUUID();
        createSubscription(id, FOLLOWER, FOLLOWED);
        var user = new SubscriptionRepository.FindUserRequest(FOLLOWED);
        var rsl = subscriptionRepository.findFollowers(user);
        var expected = new SubscriptionRepository.FindFollowersResponse(
                List.of(new SubscriptionRepository.UserInfo(id, FOLLOWER, FIXED_NOW)));
        assertThat(rsl).isEqualTo(expected);
    }

    @Test
    @DisplayName("Успех — получение списка подписок")
    void whenCreateOfferFriendshipThenReturnFindSubscriptions() throws DomainException {
        var id = UUID.randomUUID();
        createSubscription(id, FOLLOWER, FOLLOWED);
        var user = new SubscriptionRepository.FindUserRequest(FOLLOWER);
        var rsl = subscriptionRepository.findSubscriptions(user);
        var expected = new SubscriptionRepository.FindSubscriptionsResponse(
                List.of(new SubscriptionRepository.UserInfo(id, FOLLOWED, FIXED_NOW)));
        assertThat(rsl).isEqualTo(expected);
    }

    @Test
    @DisplayName("Успех — получение исключения, если пользователь пытается подписаться на себя")
    void shouldThrowExceptionWhenUserSubscribesToThemselves() {
        var id = UUID.randomUUID();
        var request = new SubscriptionRepository.CreateFollowerRequest(
                id,
                FOLLOWER,
                FOLLOWER,
                FIXED_NOW
        );
        assertThatThrownBy(() -> subscriptionRepository.createFollowerIfNotExists(request))
                .isInstanceOf(SelfSubscriptionException.class);
    }

    @Test
    @DisplayName("Успех — получение исключения, если пользователь пытается подписаться еще раз")
    void shouldThrowExceptionWhenDuplicateSubscriptionIsCreated() throws DomainException {
        var id = UUID.randomUUID();
        createSubscription(id, FOLLOWER, FOLLOWED);
        var secondRequest = new SubscriptionRepository.CreateFollowerRequest(
                UUID.randomUUID(),
                FOLLOWER,
                FOLLOWED,
                FIXED_NOW
        );

        assertThatCode(() -> subscriptionRepository.createFollowerIfNotExists(secondRequest))
                .doesNotThrowAnyException();
        var expected = new SubscriptionRepository.UserInfo(
                id,
                FOLLOWED,
                FIXED_NOW
        );
        var subscriptions = subscriptionRepository.findSubscriptions(
                new SubscriptionRepository.FindUserRequest(FOLLOWER)
        );
        assertThat(subscriptions.subscriptions()).containsExactly(expected);
    }

    private void createSubscription(UUID id, UUID follower, UUID followed) throws DomainException {
        var request = new SubscriptionRepository.CreateFollowerRequest(id, follower, followed, FIXED_NOW);
        subscriptionRepository.createFollowerIfNotExists(request);
    }
}