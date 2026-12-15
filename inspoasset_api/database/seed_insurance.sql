-- =====================================================
-- Seed: Insurance (PostgreSQL)
-- =====================================================
-- Run after schema exists. Replace ORG001 with your org_id.
-- =====================================================

INSERT INTO tbl_insurance (insurance_id, name, insurance_company, description, policy_no, start_date, end_date, status, coverage, limits, deductible, premium, phone_no, email, created_on, modified_on, version_no, org_id) VALUES
('INS001', 'Fleet Equipment Policy', 'Global Risk Insurance', 'Comprehensive coverage for heavy machinery fleet', 'POL-2025-001', '2025-01-01', '2025-12-31', 'Active', 'All Risk', '5000000', '25000', '185000', '+1-555-1001', 'fleet@globalrisk.com', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('INS002', 'Excavators & Loaders', 'Industrial Cover Ltd', 'Cover for excavators and wheel loaders', 'POL-2025-002', '2025-02-01', '2026-01-31', 'Active', 'All Risk', '2000000', '15000', '92000', '+1-555-1002', 'industrial@coverltd.com', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('INS003', 'Forklift & MHE Policy', 'Asset Protect Inc', 'Material handling equipment insurance', 'POL-2025-003', '2025-03-15', '2026-03-14', 'Active', 'All Risk', '500000', '5000', '22000', '+1-555-1003', 'mhe@assetprotect.com', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('INS004', 'Site Liability - HQ', 'SafeSite Insurance', 'Third-party liability for headquarters plant', 'POL-2025-004', '2025-01-01', '2025-12-31', 'Active', 'Liability', '10000000', '50000', '45000', '+1-555-1004', 'hq@safesite.com', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('INS005', 'North Complex Coverage', 'Regional Insurers', 'Property and equipment at North Industrial', 'POL-2025-005', '2025-04-01', '2026-03-31', 'Active', 'All Risk', '3000000', '20000', '68000', '+1-555-1005', 'north@regionalins.com', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('INS006', 'Expired - Old Fleet Policy', 'Global Risk Insurance', 'Previous year fleet policy', 'POL-2024-001', '2024-01-01', '2024-12-31', 'Expired', 'All Risk', '4000000', '20000', '165000', '+1-555-1001', 'fleet@globalrisk.com', '2026-02-21', '2026-02-21', 0, 'ORG001');
