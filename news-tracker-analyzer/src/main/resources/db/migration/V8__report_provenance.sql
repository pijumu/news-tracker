-- Newer external figures must survive changes in the embedded bootstrap data.
ALTER TABLE financial_reports ADD COLUMN external_source boolean NOT NULL DEFAULT false;
