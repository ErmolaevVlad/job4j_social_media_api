package ru.job4j.socialmediaapi.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.job4j.socialmediaapi.controller.dto.CreatePostRequest;
import ru.job4j.socialmediaapi.exception.PostNotFoundException;
import ru.job4j.socialmediaapi.port.CurrentUserProvider;
import ru.job4j.socialmediaapi.repository.JdbcPostRepository;
import ru.job4j.socialmediaapi.repository.PostRepository;
import ru.job4j.socialmediaapi.repository.PostStatus;

import java.time.Instant;
import java.util.UUID;

@Service
@Profile("local")
@RequiredArgsConstructor
public class PostService {

    private final JdbcPostRepository jdbcPostRepository;
    private final CurrentUserProvider currentUserProvider;

    @Transactional
    public PostRepository.CreatePostResponse createPost(CreatePostRequest request) {
        var createPostRequest = new PostRepository.CreatePostRequest(
                UUID.randomUUID(),
                currentUserProvider.currentUserId(),
                request.getTitle(),
                request.getContent(),
                PostStatus.PUBLISHED,
                Instant.now(),
                Instant.now()
        );
        return jdbcPostRepository.createPost(createPostRequest);
    }

    @Transactional
    public PostRepository.FindPostResponse getPostById(UUID id) {
        return jdbcPostRepository.findById(new PostRepository.FindPostRequest(id))
                .orElseThrow(() -> new PostNotFoundException(String.format("Post not found with ID: %s", id)));
    }
}
