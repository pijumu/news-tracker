package ru.newstracker.scrapper.news.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.FeedPollingService;

@Component
public class NewsJob {
    private final FeedPollingService polling;

    public NewsJob(FeedPollingService polling) {
        this.polling = polling;
    }

    @Scheduled(fixedDelayString = "${tracker.poll-delay:PT2M}")
    public void collect() {
        polling.collect();
    }
}
