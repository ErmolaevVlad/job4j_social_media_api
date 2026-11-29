package ru.job4j.socialmediaapi.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.job4j.socialmediaapi.controller.api.FeedApi;
import ru.job4j.socialmediaapi.controller.dto.FeedPageResponse;
import ru.job4j.socialmediaapi.controller.presenters.FeedPresenter;
import ru.job4j.socialmediaapi.service.FeedService;

@RestController
@Profile("local")
@RequiredArgsConstructor
public class FeedController implements FeedApi {

    private final FeedService feedService;
    private final FeedPresenter feedPresenter;

    @Override
    public ResponseEntity<FeedPageResponse> getCurrentUserFeed(Integer page, Integer size) {
        var result = feedService.getCurrentUserFeed(page, size);
        var response = feedPresenter.presentFeedPageResponse(result, page, size);
        return ResponseEntity.ok(response);
    }
}
