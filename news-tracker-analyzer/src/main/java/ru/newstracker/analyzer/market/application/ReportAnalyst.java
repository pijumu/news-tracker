package ru.newstracker.analyzer.market.application;

import java.util.*;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.intelligence.application.*;
import ru.newstracker.analyzer.market.domain.*;

@Component
class ReportAnalyst {
    record Opinion(String tone, String explanation, String model) {}

    private final LanguageModel llm;

    ReportAnalyst(LanguageModel llm) {
        this.llm = llm;
    }

    Opinion analyze(ReportComparison data) {
        var facts = ReportInsights.derive(data);
        var prompt =
                data.context()
                        + " "
                        + facts.headline()
                        + " Варианты интерпретации: "
                        + facts.interpretations();
        var answer =
                llm.complete(
                        """
            Ты анализируешь отчёт компании. Сопоставь результат с историей. Выбери в поле insight один ключ самого
            информативного объяснения. При наличии фактического тренда предпочти его общим оговоркам.
            Оцени новость для бизнеса в поле tone: positive, negative, neutral или mixed. Только JSON.
            """,
                        prompt,
                        StructuredAnswer.schema(
                                Map.of(
                                        "insight",
                                        Map.of(
                                                "type",
                                                "string",
                                                "enum",
                                                List.copyOf(facts.interpretations().keySet())))));
        return new Opinion(
                StructuredAnswer.tone(answer),
                facts.explain(answer.path("insight").asString("")),
                llm.name());
    }
}
