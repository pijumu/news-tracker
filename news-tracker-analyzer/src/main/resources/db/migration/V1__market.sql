CREATE TABLE candles (
    ticker text NOT NULL,
    trading_day date NOT NULL,
    opening numeric NOT NULL,
    high numeric NOT NULL,
    low numeric NOT NULL,
    closing numeric NOT NULL,
    volume bigint NOT NULL,
    PRIMARY KEY (ticker, trading_day),
    CHECK (low > 0 AND low <= least(opening, closing) AND high >= greatest(opening, closing))
);

CREATE TABLE articles (
    id uuid PRIMARY KEY,
    ticker text NOT NULL,
    source text NOT NULL,
    title text NOT NULL,
    url text NOT NULL,
    published_at timestamptz NOT NULL,
    received_at timestamptz NOT NULL DEFAULT now(),
    status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','SIGNAL','BELOW','NO_DATA')),
    change_pct numeric,
    peak_at timestamptz,
    next_attempt timestamptz DEFAULT now(),
    UNIQUE (ticker, url)
);

CREATE INDEX news_feed ON articles (ticker, published_at DESC);
CREATE INDEX work_queue ON articles (next_attempt) WHERE status = 'PENDING';

CREATE TABLE bookmarks (
    article_id uuid PRIMARY KEY REFERENCES articles ON DELETE CASCADE,
    saved_at timestamptz NOT NULL DEFAULT now()
);
