package ru.job4j.socialmediaapi.controller.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.local.current-user-id=11111111-1111-1111-1111-111111111111")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class PostControllerApiE2ETest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Успешное создание поста и его последующее чтение по заголовку Location")
    void whenCreatePostThenCanReadItByLocation() throws Exception {
        String expectedAuthorId = "11111111-1111-1111-1111-111111111111";
        String requestBody = """
                {
                  "title": "Тестовый заголовок",
                  "content": "Текст новой публикации"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        String location = createResult.getResponse().getHeader("Location");
        assertThat(location).isNotBlank();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());

        MvcResult getResult = mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode foundJson = objectMapper.readTree(getResult.getResponse().getContentAsString());

        assertThat(createdJson.get("id").asString()).isNotBlank();
        assertThat(foundJson.get("id").asString()).isEqualTo(createdJson.get("id").asString());

        assertThat(createdJson.get("authorId").asString()).isEqualTo(expectedAuthorId);
        assertThat(foundJson.get("authorId").asString()).isEqualTo(createdJson.get("authorId").asString());

        assertThat(foundJson.get("title").asString()).isEqualTo(createdJson.get("title").asString());
        assertThat(foundJson.get("content").asString()).isEqualTo(createdJson.get("content").asString());
    }

    @Test
    @DisplayName("Возврат 404 Not Found при попытке прочитать несуществующий пост")
    void whenGetNonExistentPostThenReturn404() throws Exception {
        UUID randomId = UUID.randomUUID();

        mockMvc.perform(get("/api/posts/{id}", randomId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Post not found with ID: " + randomId));
    }
}