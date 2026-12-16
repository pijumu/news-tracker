package ru.newstracker.scrapper.candles.application;

import ru.newstracker.scrapper.candles.domain.CandleBatch;

public interface CandlePublisher {
    void publish(CandleBatch batch);
}
