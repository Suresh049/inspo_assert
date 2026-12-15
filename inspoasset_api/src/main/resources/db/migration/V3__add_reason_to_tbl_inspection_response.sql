ALTER TABLE tbl_inspection_response
ADD COLUMN IF NOT EXISTS reason VARCHAR(1000);
