ALTER TABLE candles ADD COLUMN as_of timestamptz NOT NULL DEFAULT '-infinity';
ALTER TABLE articles ADD COLUMN category text;
CREATE INDEX unclassified_articles ON articles(id) WHERE category IS NULL;
CREATE INDEX signals_by_company ON articles(ticker, published_at DESC) WHERE status = 'SIGNAL';
