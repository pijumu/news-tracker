CREATE TABLE stories (
    url text PRIMARY KEY,
    source text NOT NULL,
    title text NOT NULL,
    published_at timestamptz NOT NULL,
    priority int NOT NULL,
    attempts int NOT NULL DEFAULT 0,
    next_attempt timestamptz DEFAULT now(),
    scores jsonb,
    tone text,
    model text
);
CREATE INDEX story_queue ON stories(priority DESC, published_at DESC) WHERE next_attempt IS NOT NULL;
CREATE INDEX article_url ON articles(url);
INSERT INTO stories(url, source, title, published_at, priority)
SELECT DISTINCT ON (url) url, source, title, published_at,
       CASE WHEN status='SIGNAL' THEN 80 ELSE 40 END
FROM articles WHERE category IS DISTINCT FROM 'UNRELATED'
ORDER BY url, (status='SIGNAL') DESC;

CREATE TABLE financial_reports (
    ticker text NOT NULL,
    period text NOT NULL CHECK (period IN ('FY','H1')),
    year int NOT NULL,
    value numeric NOT NULL,
    url text NOT NULL,
    revision int NOT NULL DEFAULT 1,
    attempts int NOT NULL DEFAULT 0,
    next_attempt timestamptz DEFAULT now(),
    explanation text,
    tone text,
    model text,
    PRIMARY KEY (ticker,period,year)
);
CREATE INDEX report_queue ON financial_reports(next_attempt) WHERE next_attempt IS NOT NULL;

CREATE TABLE intraday (
    ticker text NOT NULL,
    traded_at timestamp NOT NULL,
    closing numeric NOT NULL CHECK(closing>0),
    as_of timestamptz NOT NULL,
    PRIMARY KEY (ticker, traded_at)
);
