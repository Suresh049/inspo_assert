ALTER TABLE tbl_inspection_response
    ADD COLUMN IF NOT EXISTS available_spare VARCHAR(255),
    ADD COLUMN IF NOT EXISTS service_type VARCHAR(255);
