-- Asset attribute definition: org-scoped, optional category scope, type and governance
CREATE TABLE tbl_asset_attribute_definition (
    attribute_definition_id VARCHAR(255) NOT NULL PRIMARY KEY,
    org_id VARCHAR(255) NOT NULL,
    attribute_code VARCHAR(100) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    data_type VARCHAR(50) NOT NULL,
    unit VARCHAR(50),
    allowed_values TEXT,
    category_id VARCHAR(255),
    is_required BOOLEAN DEFAULT FALSE,
    sort_order INTEGER DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_on TIMESTAMP,
    modified_on TIMESTAMP,
    created_by VARCHAR(255),
    modified_by VARCHAR(255),
    version_no INTEGER DEFAULT 0,
    CONSTRAINT uq_attr_def_org_code UNIQUE (org_id, attribute_code)
);

CREATE INDEX idx_attr_def_org_status ON tbl_asset_attribute_definition(org_id, status);
CREATE INDEX idx_attr_def_org_category ON tbl_asset_attribute_definition(org_id, category_id);

-- Asset attribute value: one value per (asset, definition)
CREATE TABLE tbl_asset_attribute_value (
    id BIGSERIAL PRIMARY KEY,
    asset_id VARCHAR(255) NOT NULL,
    attribute_definition_id VARCHAR(255) NOT NULL,
    value_text TEXT,
    value_number DOUBLE PRECISION,
    value_date TIMESTAMP,
    value_boolean BOOLEAN,
    created_on TIMESTAMP,
    modified_on TIMESTAMP,
    created_by VARCHAR(255),
    modified_by VARCHAR(255),
    CONSTRAINT fk_attr_val_asset FOREIGN KEY (asset_id) REFERENCES tbl_assets(asset_id) ON DELETE CASCADE,
    CONSTRAINT fk_attr_val_def FOREIGN KEY (attribute_definition_id) REFERENCES tbl_asset_attribute_definition(attribute_definition_id) ON DELETE RESTRICT,
    CONSTRAINT uq_attr_val_asset_def UNIQUE (asset_id, attribute_definition_id)
);

CREATE INDEX idx_attr_val_asset ON tbl_asset_attribute_value(asset_id);
CREATE INDEX idx_attr_val_def ON tbl_asset_attribute_value(attribute_definition_id);
