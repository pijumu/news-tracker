package ru.newstracker.scrapper.reports.application;

import ru.newstracker.scrapper.reports.domain.ReportEvent;

public interface ReportPublisher {
    void publish(ReportEvent report);
}
