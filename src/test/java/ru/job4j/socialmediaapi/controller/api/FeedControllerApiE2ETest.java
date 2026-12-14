package ru.job4j.socialmediaapi.controller.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.job4j.socialmediaapi.repository.PostRepository;
import ru.job4j.socialmediaapi.repository.PostStatus;
import ru.job4j.socialmediaapi.repository.SubscriptionRepository;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.local.current-user-id=11111111-1111-1111-1111-111111111111")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class FeedControllerApiE2ETest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Test
    @DisplayName("Лента содержит опубликованный пост автора, на которого подписан читатель")
    void whenSubscribedToAuthorThenFeedContainsAuthorPost() throws Exception {
        UUID readerId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID authorId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID postId = UUID.randomUUID();
        Instant now = Instant.now();

        subscriptionRepository.createFollowerIfNotExists(new SubscriptionRepository.CreateFollowerRequest(
                UUID.randomUUID(),
                readerId,
                authorId,
                now
        ));

        postRepository.createPost(new PostRepository.CreatePostRequest(
                postId,
                authorId,
                "Заголовок поста для ленты",
                "Текст публикации в ленте",
                PostStatus.PUBLISHED,
                now,
                now
        ));

        mockMvc.perform(get("/api/feed")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.items[*].id", hasItem(postId.toString())))
                .andExpect(jsonPath("$.items[?(@.id == '" + postId + "')].authorId", hasItem(authorId.toString())))
                .andExpect(jsonPath("$.items[?(@.id == '" + postId + "')].title", hasItem("Заголовок поста для ленты")))
                .andExpect(jsonPath("$.items[?(@.id == '" + postId + "')].content", hasItem("Текст публикации в ленте")));
    }
}