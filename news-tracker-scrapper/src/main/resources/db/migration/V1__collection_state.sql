CREATE TABLE scrapper.candle_cursor (
    ticker text PRIMARY KEY,
    last_day date NOT NULL,
    acknowledged_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE scrapper.feed_cursor (
    source text PRIMARY KEY,
    checked_through timestamptz NOT NULL,
    oldest_available timestamptz,
    gap_since timestamptz,
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE scrapper.news_outbox (
    id uuid PRIMARY KEY,
    source text NOT NULL,
    payload text NOT NULL,
    queued_at timestamptz NOT NULL DEFAULT now(),
    published_at timestamptz
);
CREATE INDEX undelivered ON scrapper.news_outbox(queued_at) WHERE published_at IS NULL;

CREATE TABLE scrapper.report_cursor (
    filename text PRIMARY KEY,
    fingerprint text NOT NULL,
    acknowledged_at timestamptz NOT NULL DEFAULT now()
);
