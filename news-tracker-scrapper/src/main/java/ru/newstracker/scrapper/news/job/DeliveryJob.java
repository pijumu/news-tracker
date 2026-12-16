package ru.newstracker.scrapper.news.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.NewsService;

@Component
public record DeliveryJob(NewsService news) {
    @Scheduled(fixedDelay = 2000)
    public void deliver() {
        news.deliver();
    }
}
