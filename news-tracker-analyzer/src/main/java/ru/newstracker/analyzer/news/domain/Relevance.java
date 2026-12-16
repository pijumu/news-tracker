package ru.newstracker.analyzer.news.domain;

import java.util.*;
import ru.newstracker.analyzer.market.domain.Company;

public record Relevance(Map<Company, Integer> scores, String tone, String model) {
    public Relevance {
        scores = Map.copyOf(scores);
        if (scores.size() != Company.values().length
                || scores.values().stream().anyMatch(s -> s < 0 || s > 100))
            throw new IllegalArgumentException("Expected a score in 0..100 for each company");
    }

    public List<Company> related(int threshold) {
        return scores.entrySet().stream()
                .filter(entry -> entry.getValue() >= threshold)
                .map(Map.Entry::getKey)
                .toList();
    }
}
