package ru.newstracker.analyzer.news.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.newstracker.analyzer.news.storage.StoryRepository;

@Service
public class StoryReviewService {
    private final StoryRepository stories;
    private final NewsService news;
    private final HeadlineAnalyst analyst;
    private final int threshold;

    public StoryReviewService(
            StoryRepository stories,
            NewsService news,
            HeadlineAnalyst analyst,
            @Value("${llm.threshold:75}") int threshold) {
        if (threshold < 1 || threshold > 100)
            throw new IllegalArgumentException("Invalid LLM threshold");
        this.stories = stories;
        this.news = news;
        this.analyst = analyst;
        this.threshold = threshold;
    }

    public boolean review() {
        var claimed = stories.claim();
        if (claimed.isEmpty()) return false;
        var story = claimed.get();
        try {
            var answer = analyst.analyze(story);
            news.apply(story, answer, threshold);
            return true;
        } catch (RuntimeException e) {
            stories.retry(story);
            throw e;
        }
    }
}
