package com.stanbic.botswana.assetmonitor.tenant.role.controller;

import com.stanbic.botswana.assetmonitor.platform.model.MenuItem;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.repository.MenuItemRepository;
import com.stanbic.botswana.assetmonitor.platform.security.RbacAuthorityService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/menus")
public class MenuController {

    private final MenuItemRepository menuRepo;
    private final RbacAuthorityService rbacAuthorityService;

    public MenuController(MenuItemRepository menuRepo, RbacAuthorityService rbacAuthorityService) {
        this.menuRepo = menuRepo;
        this.rbacAuthorityService = rbacAuthorityService;
    }

    @GetMapping
    public List<MenuItem> listAllMenus() {
        return menuRepo.findByActiveTrueOrderBySortOrderAsc();
    }

    @GetMapping("/my")
    public List<Map<String, Object>> getMyMenuPermissions(Authentication authentication) {
        String orgId = TenantContext.getCurrentTenant();
        String roleCode = "VIEWER";
        if (authentication != null) {
            roleCode = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(a -> a.startsWith("ROLE_"))
                    .map(a -> a.substring("ROLE_".length()))
                    .findFirst()
                    .orElse("VIEWER");
        }
        return rbacAuthorityService.getMenuPermissionsForRole(orgId, roleCode);
    }
}
