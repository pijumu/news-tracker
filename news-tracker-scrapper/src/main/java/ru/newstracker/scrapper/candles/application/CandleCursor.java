package ru.newstracker.scrapper.candles.application;

import java.time.LocalDate;
import java.util.Optional;
import ru.newstracker.scrapper.candles.domain.Company;

public interface CandleCursor {
    Optional<LocalDate> last(Company ticker);

    void acknowledge(Company ticker, LocalDate day);
}
