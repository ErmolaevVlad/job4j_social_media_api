package ru.job4j.socialmediaapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.job4j.socialmediaapi.controller.api.PostsApi;
import ru.job4j.socialmediaapi.controller.dto.CreatePostRequest;
import ru.job4j.socialmediaapi.controller.dto.CreatePostResponse;
import ru.job4j.socialmediaapi.controller.dto.GetPostResponse;
import ru.job4j.socialmediaapi.controller.presenters.PostPresenter;
import ru.job4j.socialmediaapi.service.PostService;

import java.net.URI;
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
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @Override
    public ResponseEntity<GetPostResponse> getPostById(UUID id) {
        var result = postService.getPostById(id);
        var response = postPresenter.presentGetPostResponse(result);
        return ResponseEntity.ok(response);
    }
}
