-- =====================================================
-- Platform Seed Data: Menus & Subscription Plans
-- =====================================================

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'DASHBOARD', 'Live Dashboard', NULL, '/dashboard', 'Activity', 1, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'DASHBOARD');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'ASSETS', 'Fixed Assets', NULL, '/assets', 'Package', 2, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'ASSETS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'READERS', 'RFID & BLE Gateways', NULL, '/readers', 'Radio', 3, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'READERS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'ZONES', 'Locations & Zones', NULL, '/zones', 'MapPin', 4, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'ZONES');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'ALERTS', 'Alerts & Rules', NULL, '/alerts', 'Bell', 5, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'ALERTS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'RECONCILIATION', 'Reconciliation', NULL, '/reconciliation', 'GitCompare', 6, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'RECONCILIATION');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'OPERATIONS', 'Operations', NULL, '/operations', 'ClipboardList', 7, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'OPERATIONS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'AUCTIONS', 'Auctions', NULL, '/auctions', 'Gavel', 8, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'AUCTIONS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'BIDDERS', 'Bidders', NULL, '/bidders', 'Users', 9, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'BIDDERS');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'INSURANCE', 'Insurance', NULL, '/insurance', 'Shield', 10, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'INSURANCE');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'AUDIT', 'Audit & Reports', NULL, '/audit', 'FileText', 11, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'AUDIT');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'USERS_ROLES', 'Users & Roles', NULL, '/users-roles', 'UserCog', 12, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'USERS_ROLES');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'ORGANIZATION', 'Organization Settings', NULL, '/organization', 'Building2', 13, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'ORGANIZATION');

INSERT INTO public.menus (menu_code, menu_name, parent_code, route_path, icon, sort_order, is_active)
SELECT 'SECURITY_PLANS', 'Security & Plans', NULL, '/security-plans', 'Lock', 14, TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.menus WHERE menu_code = 'SECURITY_PLANS');

-- Subscription Plans
INSERT INTO public.subscription_plans (plan_code, plan_name, description, max_assets, max_gateways, retention_days, monthly_price, currency, is_active)
SELECT 'TRIAL', '14-Day Free Trial', 'Full access evaluation with starter zones and alert rules', 250, 10, 90, 0, 'BWP', TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.subscription_plans WHERE plan_code = 'TRIAL');

INSERT INTO public.subscription_plans (plan_code, plan_name, description, max_assets, max_gateways, retention_days, monthly_price, currency, is_active)
SELECT 'STANDARD', 'Standard Branch', 'Multi-branch asset monitoring with automated reconciliation', 5000, 50, 365, 4500, 'BWP', TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.subscription_plans WHERE plan_code = 'STANDARD');

INSERT INTO public.subscription_plans (plan_code, plan_name, description, max_assets, max_gateways, retention_days, monthly_price, currency, is_active)
SELECT 'ENTERPRISE', 'Enterprise Bank', 'Unlimited assets, gateways, and 7-year regulatory audit retention', NULL, NULL, 2555, 14500, 'BWP', TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.subscription_plans WHERE plan_code = 'ENTERPRISE');
