package ru.newstracker.scrapper.reports.application;

import java.util.Optional;
import ru.newstracker.scrapper.reports.domain.*;

public interface FilingSource {
    Optional<Filing> latest(Filing.Issuer issuer, Filing.Period period);

    ReportEvent extract(Filing filing);
}
