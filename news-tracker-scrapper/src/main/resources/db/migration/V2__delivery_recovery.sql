ALTER TABLE scrapper.news_outbox
    ADD COLUMN attempts integer NOT NULL DEFAULT 0,
    ADD COLUMN next_attempt timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN quarantined boolean NOT NULL DEFAULT false;

CREATE TABLE scrapper.feed_gaps(
    source text NOT NULL,
    since timestamptz NOT NULL,
    through timestamptz NOT NULL,
    attempts integer NOT NULL DEFAULT 0,
    next_attempt timestamptz NOT NULL DEFAULT now()+interval '30 minutes',
    PRIMARY KEY (source,since)
);
INSERT INTO scrapper.feed_gaps(source,since,through)
SELECT source,gap_since,checked_through FROM scrapper.feed_cursor WHERE gap_since IS NOT NULL;
