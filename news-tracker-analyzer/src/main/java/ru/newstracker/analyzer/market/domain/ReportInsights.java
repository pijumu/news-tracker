package ru.newstracker.analyzer.market.domain;

import java.math.*;
import java.util.*;

public record ReportInsights(String headline, Map<String, String> interpretations) {
    public static ReportInsights derive(ReportComparison data) {
        var r = data.current();
        var history = new TreeMap<Integer, BigDecimal>();
        for (var p : data.points()) {
            if (p.period() == r.period() && p.year() < r.year()) history.put(p.year(), p.value());
        }
        var previous = history.lastEntry();
        var base = previous.getValue();
        var delta = r.value().compareTo(base);
        var comparison =
                previous.getKey() == r.year() - 1
                        ? "год к году"
                        : "к сопоставимому периоду " + previous.getKey() + " года";
        var changes = delta == 0 ? " не изменилась " : delta > 0 ? " выросла " : " снизилась ";
        String headline = data.metric() + changes + comparison + ".";
        var facts = new LinkedHashMap<String, String>();
        if (history.size() >= 2) {
            var maximum = Collections.max(history.values());
            var minimum = Collections.min(history.values());
            if (r.value().compareTo(maximum) > 0)
                facts.put(
                        "high",
                        "Это лучший результат среди сопоставимых отчётов с "
                                + history.firstKey()
                                + " года.");
            if (r.value().compareTo(minimum) < 0)
                facts.put(
                        "low",
                        "Это минимальное значение в ряду с " + history.firstKey() + " года.");
            var earlier = history.get(r.year() - 2);
            if (earlier != null && history.containsKey(r.year() - 1)) {
                var before = base.compareTo(earlier);
                if (delta > 0 && before < 0)
                    facts.put("rebound", "Рост сменил прошлогоднее снижение.");
                if (delta < 0 && before > 0)
                    facts.put("reversal", "Прошлогодний рост сменился снижением.");
                if (delta > 0 && before > 0 && earlier.signum() > 0) {
                    var faster = r.value().multiply(earlier).compareTo(base.multiply(base));
                    if (faster != 0)
                        facts.put(
                                "pace",
                                faster > 0
                                        ? "Темп роста увеличился по сравнению с прошлым годом."
                                        : "Рост продолжается, хотя его темп замедлился.");
                }
            }
        }
        if (data.metric().equals("Выручка")) {
            facts.put(
                    "margin",
                    "Чтобы оценить рентабельность, стоит сопоставить выручку с расходами и прибылью.");
            facts.put(
                    "volume",
                    "Для оценки спроса важно отделить изменение цен от динамики объёмов продаж.");
        } else {
            facts.put(
                    "quality",
                    "Устойчивость результата зависит в том числе от вклада разовых доходов и расходов.");
            facts.put(
                    "capital",
                    "Для оценки отдачи на капитал важно сравнить прибыль с величиной собственного капитала.");
        }
        return new ReportInsights(headline, Collections.unmodifiableMap(facts));
    }

    public String explain(String key) {
        if (!interpretations.containsKey(key))
            throw new IllegalArgumentException("Invalid interpretation");
        return headline + " " + interpretations.get(key);
    }
}
