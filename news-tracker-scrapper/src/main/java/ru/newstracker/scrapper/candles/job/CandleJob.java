package ru.newstracker.scrapper.candles.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.candles.application.CandleService;

@Component
public class CandleJob {
    private final CandleService service;

    public CandleJob(CandleService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${tracker.refresh:PT5M}")
    public void collect() {
        service.refresh();
    }
}
