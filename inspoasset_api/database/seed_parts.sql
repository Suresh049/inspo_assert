-- =====================================================
-- Seed: Parts / Spares (PostgreSQL)
-- =====================================================
-- Run after schema exists. Replace ORG001 with your org_id.
-- Depends on: tbl_assets (AST001+), tbl_site (SITE001+), tbl_vendor (VEN001+).
-- =====================================================

INSERT INTO tbl_spare (spare_id, asset_id, part_name, part_number, part_price, part_quantity, site, vendor, category, created_on, modified_on, version_no, org_id) VALUES
('SPR001', 'AST001', 'Track roller assembly', 'CAT-TR-320-01', '1250', '2', 'SITE001', 'VEN001', 'UNDERCARRIAGE', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR002', 'AST001', 'Hydraulic filter', 'CAT-HF-320', '85', '12', 'SITE001', 'VEN001', 'FILTERS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR003', 'AST006', 'D6 Blade cutting edge', 'CAT-D6-BLADE-01', '420', '1', 'SITE001', 'VEN001', 'BLADE', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR004', 'AST011', 'WA380 Bucket teeth', 'KOM-WA380-TH-10', '35', '20', 'SITE001', 'VEN002', 'BUCKET', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR005', 'AST015', 'Forklift mast roller', 'LINDE-H25-MR', '180', '4', 'SITE005', 'VEN005', 'MAST', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR006', 'AST017', '336 Engine air filter', 'CAT-336-AF', '120', '6', 'SITE002', 'VEN001', 'FILTERS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR007', 'AST023', '624K Hydraulic pump seal kit', 'DEW-624K-SEAL', '340', '1', 'SITE003', 'VEN004', 'HYDRAULICS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR008', NULL, 'Hydraulic oil ISO 46 drum', 'HYD-46-55GAL', '380', '10', 'SITE001', 'VEN003', 'FLUIDS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR009', NULL, 'Grease cartridge 2kg', 'GRS-MULTI-2', '28', '50', 'SITE002', 'VEN003', 'LUBRICANTS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR010', 'AST007', '3CX Backhoe bucket', 'JCB-3CX-BUCKET-24', '2100', '1', 'SITE002', 'VEN003', 'BUCKET', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR011', 'AST013', 'HA 1230 Telehandler hose kit', 'HAUL-1230-HOSE', '450', '1', 'SITE003', 'VEN005', 'HYDRAULICS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR012', 'AST020', 'ZX350 Idler', 'HIT-ZX350-IDL', '890', '2', 'SITE005', 'VEN002', 'UNDERCARRIAGE', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR013', 'AST004', '966M Radiator', 'CAT-966M-RAD', '1850', '1', 'SITE004', 'VEN001', 'COOLING', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR014', NULL, 'Engine oil 15W-40 case', 'ENG-15W40-CASE', '95', '20', 'SITE004', 'VEN003', 'FLUIDS', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SPR015', 'AST031', 'D6 Final drive oil seal', 'CAT-D6-FD-SEAL', '220', '2', 'SITE001', 'VEN001', 'DRIVE', '2026-02-21', '2026-02-21', 0, 'ORG001');
