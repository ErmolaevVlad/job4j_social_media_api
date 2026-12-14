package ru.job4j.socialmediaapi.repository;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.api.BaseIntegrationTest;
import ru.job4j.socialmediaapi.exception.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Disabled
@Transactional
@SpringBootTest
@ActiveProfiles("local")
class JdbcFriendshipRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private OfferFriendshipRepository offerFriendshipRepository;
    @Autowired
    private FriendshipRepository friendshipRepository;

    private static final UUID USER_1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID USER_2 = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant FIXED_NOW = Instant.parse("2026-09-22T10:15:00Z");

    @Test
    @DisplayName("Успех - создание дружбы с автогенерацией UUID")
    void whenCreateFriendshipThenReturnStoredData() {
        var offerResponse = createOffer(USER_1, USER_2);

        var friendshipRequest = new FriendshipRepository.CreateFriendshipRequest(
                USER_1,
                USER_2,
                offerResponse.id(),
                FIXED_NOW
        );

        var rsl = friendshipRepository.createFriendship(friendshipRequest);

        assertThat(rsl).isNotNull();
        assertThat(rsl.get().id()).isNotNull();

        assertThat(rsl.get())
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(friendshipRequest);
    }

    @Test
    @DisplayName("Успех - вернуть список друзей")
    void whenFindFriendshipThenReturnFriends() {
        createFriendshipPair(USER_1, USER_2);

        var rsl = friendshipRepository.findFriendships(
                new FriendshipRepository.FindFriendshipsRequest(USER_1)
        );

        var expected = new FriendshipRepository.FindFriendshipsResponse(
                List.of(new FriendshipRepository.FriendshipInfo(USER_2, FIXED_NOW))
        );

        assertThat(rsl).isEqualTo(expected);
    }

    @Test
    @DisplayName("Должен выбросить исключение при нарушении chk_canonical_order (first_user_id >= second_user_id)")
    void shouldThrowExceptionWhenCanonicalOrderIsViolated() {
        var offerResponse = createOffer(USER_2, USER_1);

        var friendshipRequest = new FriendshipRepository.CreateFriendshipRequest(
                USER_2,
                USER_1,
                offerResponse.id(),
                FIXED_NOW
        );

        assertThatThrownBy(() -> friendshipRepository.createFriendship(friendshipRequest))
                .isInstanceOf(DatabaseWriteException.class);
    }

    @Test
    @DisplayName("Возвращает пустой Optional, если дружба уже существует")
    void shouldReturnEmptyOptionalWhenPairAlreadyExists() {

        var createOfferResponse = createOffer(USER_1, USER_2);

        var firstFriendshipRequest = new FriendshipRepository.CreateFriendshipRequest(
                USER_1, USER_2, createOfferResponse.id(), FIXED_NOW
        );
        friendshipRepository.createFriendship(firstFriendshipRequest);
        UUID secondOfferFriendshipId = UUID.randomUUID();

        var secondFriendshipRequest = new FriendshipRepository.CreateFriendshipRequest(
                USER_1,
                USER_2,
                secondOfferFriendshipId,
                FIXED_NOW
        );

        var result = friendshipRepository.createFriendship(secondFriendshipRequest);
        assertThat(result).isEmpty();
    }

    private OfferFriendshipRepository.CreateOfferFriendshipResponse createOffer(UUID fromUser, UUID toUser) {
        var offerRequest = new OfferFriendshipRepository.CreateOfferFriendshipRequest(
                fromUser, toUser, FriendshipStatus.PENDING, FIXED_NOW, FIXED_NOW
        );
        return offerFriendshipRepository.createOfferFriendship(offerRequest);
    }

    private void createFriendshipPair(UUID fromUser, UUID toUser) {
        var createOfferResponse = createOffer(fromUser, toUser);
        var friendshipRequest = new FriendshipRepository.CreateFriendshipRequest(
                fromUser, toUser, createOfferResponse.id(), FIXED_NOW
        );
        friendshipRepository.createFriendship(friendshipRequest);
    }
}