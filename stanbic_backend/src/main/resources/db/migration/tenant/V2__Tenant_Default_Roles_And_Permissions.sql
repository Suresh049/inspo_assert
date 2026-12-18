-- =====================================================
-- Tenant Schema V2: Default Roles & Menu Permissions
-- =====================================================

INSERT INTO roles (role_name, role_code, description, is_system_role, is_default_role, allowed_platforms, creatable_roles)
SELECT 'System Administrator', 'SYSTEM_ADMIN', 'Full organization administration, security, and tenant configuration', TRUE, FALSE, 'WEB,MOBILE', 'SYSTEM_ADMIN,SECURITY_OPS,AUDIT_OFFICER,FACILITIES_MANAGER,VIEWER'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_code = 'SYSTEM_ADMIN');

INSERT INTO roles (role_name, role_code, description, is_system_role, is_default_role, allowed_platforms, creatable_roles)
SELECT 'Security Operations', 'SECURITY_OPS', 'Live monitoring, alerts, movement approvals, and gate operations', TRUE, TRUE, 'WEB,MOBILE', 'VIEWER'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_code = 'SECURITY_OPS');

INSERT INTO roles (role_name, role_code, description, is_system_role, is_default_role, allowed_platforms, creatable_roles)
SELECT 'Audit & Compliance Officer', 'AUDIT_OFFICER', 'Read-only access to reconciliation, audit trail, and compliance reports', TRUE, FALSE, 'WEB', ''
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_code = 'AUDIT_OFFICER');

INSERT INTO roles (role_name, role_code, description, is_system_role, is_default_role, allowed_platforms, creatable_roles)
SELECT 'Facilities Manager', 'FACILITIES_MANAGER', 'Manage zones, readers, assets, auctions, and insurance policies', TRUE, FALSE, 'WEB,MOBILE', 'VIEWER'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_code = 'FACILITIES_MANAGER');

INSERT INTO roles (role_name, role_code, description, is_system_role, is_default_role, allowed_platforms, creatable_roles)
SELECT 'Viewer', 'VIEWER', 'Read-only dashboard and asset visibility', TRUE, FALSE, 'WEB', ''
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_code = 'VIEWER');

-- Grant full permissions to SYSTEM_ADMIN for all menus
INSERT INTO role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete)
SELECT r.id, m.menu_code, TRUE, TRUE, TRUE, TRUE
FROM roles r, (
    SELECT 'DASHBOARD' AS menu_code UNION ALL
    SELECT 'ASSETS' UNION ALL
    SELECT 'READERS' UNION ALL
    SELECT 'ZONES' UNION ALL
    SELECT 'ALERTS' UNION ALL
    SELECT 'RECONCILIATION' UNION ALL
    SELECT 'OPERATIONS' UNION ALL
    SELECT 'AUCTIONS' UNION ALL
    SELECT 'BIDDERS' UNION ALL
    SELECT 'INSURANCE' UNION ALL
    SELECT 'AUDIT' UNION ALL
    SELECT 'USERS_ROLES' UNION ALL
    SELECT 'ORGANIZATION' UNION ALL
    SELECT 'SECURITY_PLANS'
) m
WHERE r.role_code = 'SYSTEM_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_menu_access rma WHERE rma.role_id = r.id AND rma.menu_code = m.menu_code);

-- Grant Security Operations permissions
INSERT INTO role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete)
SELECT r.id, m.menu_code, TRUE, m.can_create, m.can_edit, FALSE
FROM roles r, (
    SELECT 'DASHBOARD' AS menu_code, FALSE AS can_create, FALSE AS can_edit UNION ALL
    SELECT 'ASSETS', TRUE, TRUE UNION ALL
    SELECT 'READERS', TRUE, TRUE UNION ALL
    SELECT 'ZONES', FALSE, FALSE UNION ALL
    SELECT 'ALERTS', TRUE, TRUE UNION ALL
    SELECT 'RECONCILIATION', TRUE, TRUE UNION ALL
    SELECT 'OPERATIONS', TRUE, TRUE UNION ALL
    SELECT 'AUDIT', FALSE, FALSE
) m
WHERE r.role_code = 'SECURITY_OPS'
  AND NOT EXISTS (SELECT 1 FROM role_menu_access rma WHERE rma.role_id = r.id AND rma.menu_code = m.menu_code);

-- Grant Audit Officer permissions (read-only)
INSERT INTO role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete)
SELECT r.id, m.menu_code, TRUE, FALSE, FALSE, FALSE
FROM roles r, (
    SELECT 'DASHBOARD' AS menu_code UNION ALL
    SELECT 'ASSETS' UNION ALL
    SELECT 'ALERTS' UNION ALL
    SELECT 'RECONCILIATION' UNION ALL
    SELECT 'AUDIT'
) m
WHERE r.role_code = 'AUDIT_OFFICER'
  AND NOT EXISTS (SELECT 1 FROM role_menu_access rma WHERE rma.role_id = r.id AND rma.menu_code = m.menu_code);

-- Grant Facilities Manager permissions
INSERT INTO role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete)
SELECT r.id, m.menu_code, TRUE, TRUE, TRUE, FALSE
FROM roles r, (
    SELECT 'DASHBOARD' AS menu_code UNION ALL
    SELECT 'ASSETS' UNION ALL
    SELECT 'READERS' UNION ALL
    SELECT 'ZONES' UNION ALL
    SELECT 'OPERATIONS' UNION ALL
    SELECT 'AUCTIONS' UNION ALL
    SELECT 'BIDDERS' UNION ALL
    SELECT 'INSURANCE'
) m
WHERE r.role_code = 'FACILITIES_MANAGER'
  AND NOT EXISTS (SELECT 1 FROM role_menu_access rma WHERE rma.role_id = r.id AND rma.menu_code = m.menu_code);

-- Grant Viewer permissions
INSERT INTO role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete)
SELECT r.id, m.menu_code, TRUE, FALSE, FALSE, FALSE
FROM roles r, (
    SELECT 'DASHBOARD' AS menu_code UNION ALL
    SELECT 'ASSETS' UNION ALL
    SELECT 'ZONES'
) m
WHERE r.role_code = 'VIEWER'
  AND NOT EXISTS (SELECT 1 FROM role_menu_access rma WHERE rma.role_id = r.id AND rma.menu_code = m.menu_code);
