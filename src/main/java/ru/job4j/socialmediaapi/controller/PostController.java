package ru.job4j.socialmediaapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.job4j.socialmediaapi.controller.api.PostsApi;
import ru.job4j.socialmediaapi.controller.dto.CreatePostRequest;
import ru.job4j.socialmediaapi.controller.dto.CreatePostResponse;
import ru.job4j.socialmediaapi.controller.dto.GetPostResponse;
import ru.job4j.socialmediaapi.controller.presenters.PostPresenter;
import ru.job4j.socialmediaapi.service.PostService;

import java.util.UUID;

@RestController
@Profile("local")
@RequiredArgsConstructor
public class PostController implements PostsApi {

    private final PostService postService;
    private final PostPresenter postPresenter;

    @Override
    public ResponseEntity<CreatePostResponse> createPost(CreatePostRequest request) {
        var result = postService.createPost(request);
        var response = postPresenter.presentCreatePostResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    public ResponseEntity<GetPostResponse> getPostById(UUID id) {
        var result = postService.getPostById(id);
        var response = postPresenter.presentGetPostResponse(result);
        return ResponseEntity.ok(response);
    }
}