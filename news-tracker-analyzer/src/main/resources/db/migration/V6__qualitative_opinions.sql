-- Regenerate early numerical summaries with the qualitative template.
UPDATE financial_reports SET model=NULL,explanation=NULL,tone=NULL,revision=revision+1,attempts=0,next_attempt=now()
WHERE explanation LIKE '%\%%' OR (attempts>0 AND model IS NULL);
