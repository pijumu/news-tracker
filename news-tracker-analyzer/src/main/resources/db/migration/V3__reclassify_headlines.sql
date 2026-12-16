-- Re-run the headline rules added for capital changes and dividends.
UPDATE articles SET category = NULL;
CREATE INDEX feed_cursor ON articles(ticker, published_at DESC, id DESC);
