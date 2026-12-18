package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.MenuItem;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class MenuItemRepository {

    private static final org.jooq.Table<?> TBL = table("public.menus");
    private final MultiTenantDslContextFactory dslFactory;

    public MenuItemRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public List<MenuItem> findByActiveTrueOrderBySortOrderAsc() {
        return dsl().selectFrom(TBL)
                .where(field("is_active").isTrue())
                .orderBy(field("sort_order").asc())
                .fetch(this::map);
    }

    public Optional<MenuItem> findByMenuCode(String menuCode) {
        return dsl().selectFrom(TBL).where(field("menu_code").eq(menuCode)).fetchOptional(this::map);
    }

    private MenuItem map(Record r) {
        MenuItem m = new MenuItem();
        m.setId(PlatformJooqHelper.toLong(r, "id"));
        m.setMenuCode(PlatformJooqHelper.str(r, "menu_code"));
        m.setMenuName(PlatformJooqHelper.str(r, "menu_name"));
        m.setParentCode(PlatformJooqHelper.str(r, "parent_code"));
        m.setRoutePath(PlatformJooqHelper.str(r, "route_path"));
        m.setIcon(PlatformJooqHelper.str(r, "icon"));
        m.setSortOrder(PlatformJooqHelper.toInt(r, "sort_order"));
        m.setActive(PlatformJooqHelper.toBool(r, "is_active"));
        return m;
    }
}
