package ru.newstracker.scrapper.candles.producer;

import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.candles.application.CandlePublisher;
import ru.newstracker.scrapper.candles.domain.CandleBatch;
import ru.newstracker.scrapper.kafka.*;

@Component
public record CandleProducer(KafkaWriter writer) implements CandlePublisher {
    public void publish(CandleBatch batch) {
        writer.send(Topics.CANDLES, batch.ticker().name(), batch);
    }
}
