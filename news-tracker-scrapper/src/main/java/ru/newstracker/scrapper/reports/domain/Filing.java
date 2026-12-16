package ru.newstracker.scrapper.reports.domain;

import java.net.URI;
import java.util.Objects;

/** The index supplies an ID only. No arbitrary download URLs enter the client. */
public record Filing(Issuer issuer, Period period, int year, long documentId) {
    public enum Period {
        FY,
        H1
    }

    public enum Issuer {
        SBER("сбербанкроссии"),
        YDEX("яндекс"),
        T("ттехнологии"),
        RAGR("русагро"),
        GAZP("газпром"),
        MTSS("мобильныетелесистемы"),
        PLZL("полюс");
        private final String nameOnCover;

        Issuer(String nameOnCover) {
            this.nameOnCover = nameOnCover;
        }

        public String nameOnCover() {
            return nameOnCover;
        }
    }

    public Filing {
        Objects.requireNonNull(issuer);
        Objects.requireNonNull(period);
        if (year < 2022 || year > 2100 || documentId <= 0)
            throw new IllegalArgumentException("Invalid filing");
    }

    public URI url() {
        return URI.create("https://www.e-disclosure.ru/portal/FileLoad.ashx?Fileid=" + documentId);
    }

    public String key() {
        return issuer + "-" + period + "-" + year;
    }
}
