-- grn_items_id is an orphaned column left over from a since-removed Hibernate
-- @ElementCollection mapping (schema was managed by hibernate.hbm2ddl.auto=update,
-- never by Flyway). No entity field maps to it today, so every insert into
-- tbl_qc_grn_item (see GrnItem entity / SapB1Service.getProductionItems) fails
-- with a NOT NULL violation. Guarded with an existence check since this column
-- was never Flyway-tracked and may not be present/identical across environments.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'tbl_qc_grn_item' AND column_name = 'grn_items_id'
    ) THEN
        ALTER TABLE tbl_qc_grn_item ALTER COLUMN grn_items_id DROP NOT NULL;
    END IF;
END $$;
