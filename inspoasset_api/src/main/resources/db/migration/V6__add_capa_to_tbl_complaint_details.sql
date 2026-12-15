ALTER TABLE tbl_complaint_details
    ADD COLUMN IF NOT EXISTS corrective_action TEXT,
    ADD COLUMN IF NOT EXISTS preventive_action TEXT;
