package ru.newstracker.analyzer.news.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.news.application.*;

@Component
class AnalysisJob {
    private final NewsService news;
    private final ReactionService reactions;

    AnalysisJob(NewsService news, ReactionService reactions) {
        this.news = news;
        this.reactions = reactions;
    }

    @Scheduled(fixedDelay = 15000)
    void run() {
        news.classifyBacklog();
        reactions.requestDue();
    }
}
