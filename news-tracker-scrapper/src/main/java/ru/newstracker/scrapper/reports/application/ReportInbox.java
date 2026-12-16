package ru.newstracker.scrapper.reports.application;

import java.util.List;
import java.util.function.Supplier;
import ru.newstracker.scrapper.reports.domain.ReportEvent;

public interface ReportInbox {
    record Entry(String name, String hash, Supplier<ReportEvent> parse) {}

    List<String> files();

    Entry read(String file);
}
