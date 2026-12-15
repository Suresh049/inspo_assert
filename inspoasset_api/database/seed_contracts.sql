-- =====================================================
-- Seed: Contract types + Contracts (PostgreSQL)
-- =====================================================
-- Run after schema exists. Replace ORG001 with your org_id.
-- Depends on: tbl_vendor (VEN001, VEN002, etc.) from seed data.
-- =====================================================

-- 1. Contract types (master). Table may be tbl_contract_Type (capital T) in some schemas.
INSERT INTO tbl_contract_type (contract_type_id, contract_type_name, category, description, validity, renewal_rule, status, created_on, modified_on, version_no, org_id) VALUES
('CTYPE001', 'Maintenance Agreement', 'SERVICE', 'Scheduled maintenance and repairs', '2026-12-31', 'ANNUAL', 'Active', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CTYPE002', 'Equipment Lease', 'LEASE', 'Equipment lease agreement', '2026-12-31', 'ANNUAL', 'Active', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CTYPE003', 'Software License', 'SOFTWARE', 'Software subscription or license', '2026-12-31', 'ANNUAL', 'Active', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CTYPE004', 'Support Contract', 'SERVICE', 'Technical support and SLA', '2026-12-31', 'ANNUAL', 'Active', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CTYPE005', 'Supply Agreement', 'PROCUREMENT', 'Parts and supplies supply agreement', '2026-12-31', 'ANNUAL', 'Active', '2026-02-21', '2026-02-21', 0, 'ORG001');

-- 2. Contracts (vendor = vendor_id from tbl_vendor). Use from_date/to_date if DB uses snake_case.
INSERT INTO tbl_contract (id, name, type, renewed, description, vendor, from_date, to_date, status, cost, created_on, modified_on, version_no, org_id) VALUES
('CNT001', 'Heavy Equipment Co - Maintenance 2025', 'CTYPE001', true, 'Annual maintenance for excavators and loaders', 'VEN001', '2025-01-01', '2025-12-31', 'Active', '125000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT002', 'Global Machinery - Fleet Lease', 'CTYPE002', false, 'Lease agreement for 10 wheel loaders', 'VEN002', '2025-03-01', '2026-02-28', 'Active', '450000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT003', 'Industrial Supply - Parts Supply', 'CTYPE005', true, 'Preferred parts supply for all sites', 'VEN003', '2025-01-15', '2025-12-15', 'Active', '85000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT004', 'Construction Equipment Corp - Support', 'CTYPE004', true, '24/7 technical support for CAT and Komatsu', 'VEN004', '2025-02-01', '2026-01-31', 'Active', '62000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT005', 'Forklift & Material - Service Agreement', 'CTYPE001', true, 'Forklift and telehandler maintenance', 'VEN005', '2025-04-01', '2026-03-31', 'Active', '38000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT006', 'Heavy Equipment Co - Extended Warranty', 'CTYPE001', false, 'Extended warranty on 20 excavators', 'VEN001', '2025-06-01', '2027-05-31', 'Active', '95000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT007', 'Global Machinery - Spare Parts Contract', 'CTYPE005', true, 'Spare parts supply for Volvo and Hitachi', 'VEN002', '2025-01-01', '2025-12-31', 'Expired', '42000', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('CNT008', 'Industrial Supply - Consumables', 'CTYPE005', true, 'Hydraulic oil and filters supply', 'VEN003', '2025-07-01', '2026-06-30', 'Active', '28000', '2026-02-21', '2026-02-21', 0, 'ORG001');
