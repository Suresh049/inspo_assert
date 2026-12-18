package com.stanbic.botswana.assetmonitor.platform.security;

import com.stanbic.botswana.assetmonitor.platform.model.MenuItem;
import com.stanbic.botswana.assetmonitor.platform.repository.MenuItemRepository;
import com.stanbic.botswana.assetmonitor.platform.service.TenantProvisioningService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Resolves tenant-scoped RBAC roles and menu permissions from the tenant schema
 * (roles + role_menu_access) and platform public.menus registry.
 */
@Service
public class RbacAuthorityService {

    private final JdbcTemplate jdbcTemplate;
    private final MenuItemRepository menuRepo;
    private final TenantProvisioningService provisioningService;

    public RbacAuthorityService(
            JdbcTemplate jdbcTemplate,
            MenuItemRepository menuRepo,
            TenantProvisioningService provisioningService) {
        this.jdbcTemplate = jdbcTemplate;
        this.menuRepo = menuRepo;
        this.provisioningService = provisioningService;
    }

    public Collection<GrantedAuthority> resolveAuthorities(String orgId, String roleCode) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        String normalizedRole = (roleCode == null || roleCode.isBlank()) ? "VIEWER" : roleCode.trim().toUpperCase();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + normalizedRole));

        for (String perm : resolvePermissionCodes(orgId, normalizedRole)) {
            authorities.add(new SimpleGrantedAuthority(perm));
        }
        return authorities;
    }

    public List<String> resolvePermissionCodes(String orgId, String roleCode) {
        List<Map<String, Object>> menus = getMenuPermissionsForRole(orgId, roleCode);
        List<String> perms = new ArrayList<>();
        for (Map<String, Object> m : menus) {
            String code = String.valueOf(m.get("menuCode"));
            if (Boolean.TRUE.equals(m.get("canView"))) perms.add("MENU_" + code + ":VIEW");
            if (Boolean.TRUE.equals(m.get("canCreate"))) perms.add("MENU_" + code + ":CREATE");
            if (Boolean.TRUE.equals(m.get("canEdit"))) perms.add("MENU_" + code + ":EDIT");
            if (Boolean.TRUE.equals(m.get("canDelete"))) perms.add("MENU_" + code + ":DELETE");
        }
        return perms;
    }

    public List<Map<String, Object>> getMenuPermissionsForRole(String orgId, String roleCode) {
        List<MenuItem> allMenus = menuRepo.findByActiveTrueOrderBySortOrderAsc();
        String normalizedRole = (roleCode == null || roleCode.isBlank()) ? "VIEWER" : roleCode.trim().toUpperCase();

        if ("SYSTEM_ADMIN".equals(normalizedRole)) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (MenuItem menu : allMenus) {
                result.add(toMenuPermMap(menu, true, true, true, true));
            }
            return result;
        }

        Map<String, Map<String, Boolean>> accessMap = loadRoleAccessFromTenantSchema(orgId, normalizedRole);
        List<Map<String, Object>> result = new ArrayList<>();
        for (MenuItem menu : allMenus) {
            Map<String, Boolean> access = accessMap.get(menu.getMenuCode());
            boolean canView = access != null && Boolean.TRUE.equals(access.get("canView"));
            boolean canCreate = access != null && Boolean.TRUE.equals(access.get("canCreate"));
            boolean canEdit = access != null && Boolean.TRUE.equals(access.get("canEdit"));
            boolean canDelete = access != null && Boolean.TRUE.equals(access.get("canDelete"));
            result.add(toMenuPermMap(menu, canView, canCreate, canEdit, canDelete));
        }
        return result;
    }

    private Map<String, Map<String, Boolean>> loadRoleAccessFromTenantSchema(String orgId, String roleCode) {
        Map<String, Map<String, Boolean>> map = new HashMap<>();
        if (orgId == null || orgId.isBlank()) {
            return map;
        }
        String schema = provisioningService.toSafeSchemaName(orgId);
        try {
            String sql = "SELECT rma.menu_code, rma.can_view, rma.can_create, rma.can_edit, rma.can_delete " +
                    "FROM " + schema + ".role_menu_access rma " +
                    "JOIN " + schema + ".roles r ON r.id = rma.role_id " +
                    "WHERE UPPER(r.role_code) = ?";
            jdbcTemplate.query(sql, rs -> {
                Map<String, Boolean> flags = new HashMap<>();
                flags.put("canView", rs.getBoolean("can_view"));
                flags.put("canCreate", rs.getBoolean("can_create"));
                flags.put("canEdit", rs.getBoolean("can_edit"));
                flags.put("canDelete", rs.getBoolean("can_delete"));
                map.put(rs.getString("menu_code"), flags);
            }, roleCode);
        } catch (Exception ignored) {
            // Fallback to empty if schema not yet migrated
        }
        return map;
    }

    private Map<String, Object> toMenuPermMap(MenuItem menu, boolean view, boolean create, boolean edit, boolean delete) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("menuCode", menu.getMenuCode());
        m.put("menuName", menu.getMenuName());
        m.put("routePath", menu.getRoutePath());
        m.put("icon", menu.getIcon());
        m.put("sortOrder", menu.getSortOrder());
        m.put("canView", view);
        m.put("canCreate", create);
        m.put("canEdit", edit);
        m.put("canDelete", delete);
        return m;
    }
}
