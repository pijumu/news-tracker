-- Retire free-text summaries, including any unfinished lease.
UPDATE financial_reports SET model=NULL,explanation=NULL,tone=NULL,revision=revision+1,attempts=0,next_attempt=now();
ALTER TABLE articles ADD COLUMN origin text NOT NULL DEFAULT 'DIRECT' CHECK(origin IN ('DIRECT','MODEL'));
UPDATE articles SET origin='MODEL' WHERE source='Банк России · ставка';
ALTER TABLE stories ADD COLUMN threshold int;
UPDATE stories SET threshold=75 WHERE scores IS NOT NULL;
UPDATE articles SET category='MACRO' WHERE source='Банк России · ставка';
