-- Keep misattributed legacy items for existing bookmarks, outside the issuer feed.
UPDATE articles SET category='UNRELATED' WHERE ticker='MTSS' AND title ~* 'МТС[ -]банк';
UPDATE articles SET category=NULL WHERE category='OTHER';
