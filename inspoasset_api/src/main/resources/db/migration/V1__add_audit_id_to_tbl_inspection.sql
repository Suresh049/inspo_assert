-- Add optional audit_id to tbl_inspection to link inspections to asset audit campaigns
ALTER TABLE tbl_inspection ADD COLUMN audit_id VARCHAR(255) NULL;
