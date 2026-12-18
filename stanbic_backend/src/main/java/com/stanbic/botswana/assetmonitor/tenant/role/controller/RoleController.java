package com.stanbic.botswana.assetmonitor.tenant.role.controller;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.security.RbacAuthorityService;
import com.stanbic.botswana.assetmonitor.platform.service.TenantProvisioningService;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final JdbcTemplate jdbcTemplate;
    private final TenantProvisioningService provisioningService;
    private final RbacAuthorityService rbacAuthorityService;

    public RoleController(
            JdbcTemplate jdbcTemplate,
            TenantProvisioningService provisioningService,
            RbacAuthorityService rbacAuthorityService) {
        this.jdbcTemplate = jdbcTemplate;
        this.provisioningService = provisioningService;
        this.rbacAuthorityService = rbacAuthorityService;
    }

    @GetMapping
    public List<Map<String, Object>> listRoles() {
        String schema = provisioningService.toSafeSchemaName(TenantContext.getCurrentTenant());
        return jdbcTemplate.queryForList(
                "SELECT id, role_name AS \"roleName\", role_code AS \"roleCode\", description, " +
                "is_system_role AS \"isSystemRole\", is_default_role AS \"isDefaultRole\", " +
                "allowed_platforms AS \"allowedPlatforms\", creatable_roles AS \"creatableRoles\", " +
                "is_active AS \"isActive\" FROM " + schema + ".roles WHERE is_active = TRUE ORDER BY id ASC");
    }

    @GetMapping("/{roleCode}/permissions")
    public List<Map<String, Object>> getRolePermissions(@PathVariable String roleCode) {
        return rbacAuthorityService.getMenuPermissionsForRole(TenantContext.getCurrentTenant(), roleCode);
    }

    @PutMapping("/{roleId}/permissions")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> updateRolePermissions(
            @PathVariable Long roleId,
            @RequestBody List<Map<String, Object>> permissions) {
        String schema = provisioningService.toSafeSchemaName(TenantContext.getCurrentTenant());
        for (Map<String, Object> item : permissions) {
            String menuCode = String.valueOf(item.get("menuCode"));
            boolean canView = Boolean.TRUE.equals(item.get("canView"));
            boolean canCreate = Boolean.TRUE.equals(item.get("canCreate"));
            boolean canEdit = Boolean.TRUE.equals(item.get("canEdit"));
            boolean canDelete = Boolean.TRUE.equals(item.get("canDelete"));

            int updated = jdbcTemplate.update(
                    "UPDATE " + schema + ".role_menu_access SET can_view = ?, can_create = ?, can_edit = ?, can_delete = ? " +
                    "WHERE role_id = ? AND menu_code = ?",
                    canView, canCreate, canEdit, canDelete, roleId, menuCode);
            if (updated == 0) {
                jdbcTemplate.update(
                        "INSERT INTO " + schema + ".role_menu_access (role_id, menu_code, can_view, can_create, can_edit, can_delete) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                        roleId, menuCode, canView, canCreate, canEdit, canDelete);
            }
        }
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
