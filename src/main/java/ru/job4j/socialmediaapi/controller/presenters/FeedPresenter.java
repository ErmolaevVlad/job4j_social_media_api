package ru.job4j.socialmediaapi.controller.presenters;

import org.springframework.stereotype.Component;
import ru.job4j.socialmediaapi.controller.dto.FeedPageResponse;
import ru.job4j.socialmediaapi.controller.dto.FeedPostItem;
import ru.job4j.socialmediaapi.repository.FeedRepository;

import java.time.ZoneOffset;

@Component
public class FeedPresenter {

    public FeedPageResponse presentFeedPageResponse(FeedRepository.FindFeedResponse source, int page, int size) {
        var items = source.posts().stream()
                .map(post -> new FeedPostItem()
                        .id(post.postId())
                        .authorId(post.authorId())
                        .title(post.title())
                        .content(post.content())
                        .status(FeedPostItem.StatusEnum.fromValue(post.status().name()))
                        .createdAt(post.createdAt().atOffset(ZoneOffset.UTC))
                        .updatedAt(post.updatedAt().atOffset(ZoneOffset.UTC))
                )
                .toList();

        return new FeedPageResponse()
                .items(items)
                .page(page)
                .size(size);
    }
}
