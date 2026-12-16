package ru.newstracker.scrapper.news.domain;

import java.util.regex.Pattern;

public enum Issuer {
    SBER("сбер(?:банк\\p{L}*|а|у|ом|е)?|sber(?:bank)?"),
    YDEX("яндекс\\p{L}*|yandex|yndx"),
    T(
            "т[\\p{Pd} ](?:технологи\\p{L}*|банк\\p{L}*)|тинькофф\\p{L}*|ткс холдинг\\p{L}*|tinkoff|tcsg|tcs group"),
    RAGR("русагро|ros agro|rusagro"),
    GAZP("газпром(?:а|ом|е|у)?(?!\\s+(?:нефт|газораспредел|межрегионгаз))|gazprom(?!\\s+neft)"),
    MTSS("мтс(?![ -]банк)|mts(?![ -]bank)"),
    PLZL("полюс(?:а|е|у|ом)?|polyus");

    private final Pattern alias;

    Issuer(String names) {
        alias =
                Pattern.compile(
                        "(?iU)\\b(?:" + names + (name().length() > 1 ? "|" + name() : "") + ")\\b");
    }

    public boolean matches(String title) {
        return alias.matcher(title).find();
    }
}
