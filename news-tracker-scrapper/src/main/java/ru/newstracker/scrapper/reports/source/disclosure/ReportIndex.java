package ru.newstracker.scrapper.reports.source.disclosure;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import ru.newstracker.scrapper.reports.domain.Filing;
import ru.newstracker.scrapper.reports.domain.Filing.*;

final class ReportIndex {
    private static final Pattern FILE =
            Pattern.compile(
                    "(?i)https://(?:www[.])?e-disclosure[.]ru/portal/FileLoad[.]ashx[?]fileid=([0-9]{1,14})");

    private ReportIndex() {}

    static Optional<Filing> latest(Issuer issuer, Period period, LocalDate today, String html) {
        var doc = Jsoup.parse(html);
        var row = doc.selectFirst("tr[field=report_url]");
        if (row == null) throw new IllegalArgumentException("No report row");
        var table = row.closest("table");
        if (table == null) throw new IllegalArgumentException("No report table");
        var headers = table.select("tr.header_row td");
        var entries = row.select("td");
        if (headers.size() != entries.size() || headers.isEmpty())
            throw new IllegalArgumentException("Unknown report columns");

        // Q2 is an index to the *document*. Values come from the six-month column in the filing.
        var pattern = Pattern.compile(period == Period.FY ? "(20[0-9]{2})" : "(20[0-9]{2})Q2");
        int latestYear = 0;
        int position = -1;
        for (int i = 0; i < headers.size(); i++) {
            var column = pattern.matcher(headers.get(i).text().strip());
            if (!column.matches()) continue;
            int year = Integer.parseInt(column.group(1));
            var end = period == Period.FY ? LocalDate.of(year, 12, 31) : LocalDate.of(year, 6, 30);
            if (year < 2022 || !end.isBefore(today) || year <= latestYear) continue;
            position = i;
            latestYear = year;
        }
        if (position < 0) return Optional.empty();
        var links = entries.get(position).select("a[href]");
        if (links.size() != 1) return Optional.empty();
        var file = FILE.matcher(links.getFirst().attr("href").strip());
        if (!file.matches()) return Optional.empty();
        return Optional.of(new Filing(issuer, period, latestYear, Long.parseLong(file.group(1))));
    }
}
