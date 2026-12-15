-- =====================================================
-- Seed: Vendor service types + Vendor services (PostgreSQL)
-- =====================================================
-- Run after schema exists. Replace ORG001 with your org_id.
-- =====================================================

-- 1. Vendor service types (master)
INSERT INTO tbl_vendor_service_type (service_type_id, service_type, description, created_on, modified_on, version_no, org_id) VALUES
('SVT001', 'Preventive Maintenance', 'Scheduled PM and inspections', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVT002', 'Repair', 'Breakdown and corrective repair', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVT003', 'Overhaul', 'Major overhaul and rebuild', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVT004', 'Inspection', 'Safety and compliance inspection', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVT005', 'Calibration', 'Calibration and alignment', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVT006', 'Parts Supply', 'Parts ordering and supply', '2026-02-21', '2026-02-21', 0, 'ORG001');

-- 2. Vendor services (service catalog). Column names: service_id, service_name, gl_account, description per entity.
INSERT INTO tbl_vendor_service (service_id, service_name, gl_account, description, created_on, modified_on, version_no, org_id) VALUES
('SVC001', 'Excavator PM - 500hr', '6100-001', 'Scheduled preventive maintenance every 500 hours', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC002', 'Excavator PM - 1000hr', '6100-002', 'Major PM at 1000 hours', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC003', 'Wheel loader PM - 500hr', '6100-003', 'Wheel loader 500hr service', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC004', 'Hydraulic system repair', '6200-001', 'Hydraulic pump/motor/cylinder repair', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC005', 'Engine overhaul', '6200-002', 'Major engine rebuild', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC006', 'Forklift annual inspection', '6300-001', 'Annual safety and compliance inspection', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC007', 'Telehandler calibration', '6300-002', 'Load cell and level calibration', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC008', 'Tire replacement', '6200-003', 'Off-road tire supply and fit', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC009', 'Track replacement', '6200-004', 'Full undercarriage track replacement', '2026-02-21', '2026-02-21', 0, 'ORG001'),
('SVC010', 'Emergency breakdown', '6200-005', '24/7 emergency repair call-out', '2026-02-21', '2026-02-21', 0, 'ORG001');
