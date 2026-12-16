package ru.newstracker.scrapper.reports.source.disclosure;

import static ru.newstracker.scrapper.reports.domain.Filing.Period.H1;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.regex.Pattern;
import ru.newstracker.scrapper.reports.domain.Filing;

/** A change in the statement layout must fail closed instead of silently shifting columns. */
record StatementRow(String label, Unit unit, boolean note, int columns, int current) {
    private static final Pattern YEAR = Pattern.compile("\\b20[0-9]{2}\\b");
    private static final Pattern INTEGER_AMOUNT = Pattern.compile("[0-9]{1,3}(?: [0-9]{3}){1,2}");
    private static final Pattern GAZPROM = Pattern.compile("(?:[0-9]{1,3} [0-9]{3} [0-9]{3})");

    enum Unit {
        BILLION("в (?:миллиардах (?:российских )?рублей|млрд руб)", 0),
        MILLION("в (?:миллионах (?:российских )?рублей|млн руб)", 3),
        THOUSAND("в тысячах рублей", 6);
        final Pattern header;
        final int scale;

        Unit(String pattern, int scale) {
            this.header = Pattern.compile(pattern);
            this.scale = scale;
        }
    }

    static StatementRow forFiling(Filing filing) {
        boolean half = filing.period() == H1;
        return switch (filing.issuer()) {
            case SBER, T ->
                    new StatementRow(
                            half ? "прибыль за период" : "прибыль за год",
                            !half && filing.issuer() == Filing.Issuer.T
                                    ? Unit.MILLION
                                    : Unit.BILLION,
                            false,
                            half ? 4 : 2,
                            0);
            case YDEX ->
                    new StatementRow("выручка", Unit.MILLION, true, half ? 4 : 2, half ? 2 : 0);
            case MTSS -> new StatementRow("выручка", Unit.MILLION, true, 2, 0);
            case PLZL -> new StatementRow("итого выручка", Unit.MILLION, false, 2, 0);
            case RAGR -> new StatementRow("выручка", Unit.THOUSAND, true, 2, 0);
            case GAZP ->
                    half
                            ? new StatementRow("выручка от продаж", Unit.MILLION, false, 4, 2)
                            : new StatementRow(
                                    "итого выручка от продаж", Unit.MILLION, false, 2, 0);
        };
    }

    boolean matches(String header, Filing filing) {
        boolean salesNote = label.equals("итого выручка от продаж");
        if (salesNote
                ? !header.contains("примечания к консолидированной")
                : !(header.contains("отчет о прибыл")
                        || header.contains("отчет о совокупном доходе"))) return false;
        // The Gazprom interim PDF has broken glyphs in the Russian currency name.
        var currency = unit.header.matcher(header);
        String table;
        if (currency.find()) table = header.substring(currency.end());
        else if (label.equals("выручка от продаж")
                && header.contains("в миллионах (!оссийских (!_ублей"))
            table = header.substring(header.indexOf("в миллионах"));
        else return false;
        int y = filing.year();
        var years =
                YEAR.matcher(table)
                        .results()
                        .limit(columns)
                        .map(m -> Integer.parseInt(m.group()))
                        .toList();
        if (columns == 2) {
            // A wrapped "restated" header lifts the prior year above the current column.
            if (filing.issuer() == Filing.Issuer.RAGR
                    && filing.period() == H1
                    && table.contains(
                            "30 июня "
                                    + (y - 1)
                                    + " года, прим. 30 июня "
                                    + y
                                    + " года пересчитано")) return true;
            return years.equals(List.of(y, y - 1));
        }
        return switch (filing.issuer()) {
            case T ->
                    header.contains("за шесть за три за шесть за три")
                            && years.equals(List.of(y, y, y - 1, y - 1));
            case SBER ->
                    header.contains("за шесть месяцев, за три месяца")
                            && years.equals(List.of(y, y - 1, y, y - 1));
            case YDEX, GAZP ->
                    (header.contains("три месяца, шесть месяцев")
                                    || header.contains("три месяца, за шесть месяцев"))
                            && years.equals(List.of(y, y - 1, y, y - 1));
            default -> false;
        };
    }

    Optional<BigDecimal> amount(String line) {
        var cells =
                Arrays.stream(line.split("\\|"))
                        .map(s -> s.replaceAll("(?U)\\s+", " ").strip())
                        .filter(s -> !s.isEmpty())
                        .toList();
        if (label.equals("выручка от продаж")
                && !cells.isEmpty()
                && cells.getFirst().matches("\\d{1,2}")) cells = cells.subList(1, cells.size());
        if (cells.isEmpty() || !cells.getFirst().equals(label)) return Optional.empty();
        if (note && (cells.size() < 2 || !cells.get(1).matches("\\d{1,2}(,\\d{1,2})?")))
            throw new IllegalArgumentException("Unexpected note reference");
        var values = cells.subList(note ? 2 : 1, cells.size());
        if (label.equals("выручка от продаж")) {
            // OCR may insert separators inside numbers. Validate all four complete triplets.
            var digits = String.join(" ", values);
            if (!digits.matches(GAZPROM + "(?: " + GAZPROM + "){3}"))
                throw new IllegalArgumentException("Invalid sales columns");
            values = GAZPROM.matcher(digits).results().map(m -> m.group()).toList();
        }
        if (values.size() != columns) throw new IllegalArgumentException("Unexpected column count");
        var amounts = values.stream().map(this::number).toList();
        return Optional.of(
                amounts.get(current)
                        .movePointLeft(unit.scale)
                        .setScale(3, RoundingMode.HALF_UP)
                        .stripTrailingZeros());
    }

    private BigDecimal number(String raw) {
        boolean decimal = unit == Unit.BILLION;
        if (decimal && !raw.matches("\\d{1,3}(?: \\d{3})*,\\d{1,2}"))
            throw new IllegalArgumentException("Invalid billions");
        if (!decimal && !INTEGER_AMOUNT.matcher(raw.replace(',', ' ')).matches())
            throw new IllegalArgumentException("Invalid integer amount");
        return new BigDecimal(raw.replace(" ", "").replace(",", decimal ? "." : ""));
    }
}
