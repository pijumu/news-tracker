package ru.newstracker.scrapper.candles.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ru.newstracker.scrapper.candles.domain.*;

public interface Exchange {
    List<Candle> intraday(Company company, LocalDate from, LocalDate until);

    List<Candle> daily(Company company, LocalDate from, LocalDate until);

    List<Candle> minutes(Company company, LocalDateTime from, LocalDate until);
}
