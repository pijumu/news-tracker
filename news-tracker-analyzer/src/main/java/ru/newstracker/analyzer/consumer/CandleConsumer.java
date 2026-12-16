package ru.newstracker.analyzer.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.application.PriceService;
import ru.newstracker.analyzer.market.domain.CandleBatch;
import ru.newstracker.analyzer.news.application.ReactionService;
import tools.jackson.databind.ObjectMapper;

@Component
class CandleConsumer {
    private final PriceService prices;
    private final ReactionService reactions;
    private final ObjectMapper json;

    CandleConsumer(PriceService prices, ReactionService reactions, ObjectMapper json) {
        this.prices = prices;
        this.reactions = reactions;
        this.json = json;
    }

    @KafkaListener(topics = "market.candles.v1", groupId = "market-history-v1")
    void accept(String payload) {
        var batch = json.readValue(payload, CandleBatch.class);
        switch (batch.interval()) {
            case DAY, INTRADAY -> prices.receive(batch);
            case MINUTE -> reactions.receive(batch);
        }
    }
}
