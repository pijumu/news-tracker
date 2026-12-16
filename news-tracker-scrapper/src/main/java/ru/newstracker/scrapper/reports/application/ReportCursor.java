package ru.newstracker.scrapper.reports.application;

public interface ReportCursor {
    boolean seen(String file, String hash);

    void acknowledge(String file, String hash);
}
