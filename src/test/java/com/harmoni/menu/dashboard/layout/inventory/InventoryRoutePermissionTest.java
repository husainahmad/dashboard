package com.harmoni.menu.dashboard.layout.inventory;

import com.harmoni.menu.dashboard.layout.security.RequiresPermission;
import com.harmoni.menu.dashboard.layout.util.Permissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryRoutePermissionTest {

    private static List<String> accepted() {
        return List.of(InventoryLayout.class.getAnnotation(RequiresPermission.class).value());
    }

    @Test
    void routeGateAcceptsTheSameReadAuthoritiesAsTheListEndpoint() {
        assertEquals(List.of(Permissions.INVENTORY_READ, Permissions.CATALOG_READ,
                Permissions.RBAC_MANAGE), accepted());
    }

    @Test
    void writeOnlyAuthoritiesAreNotAcceptedByTheReadOnlyList() {
        assertFalse(accepted().contains(Permissions.INVENTORY_WRITE));
        assertFalse(accepted().contains(Permissions.CATALOG_WRITE));
    }

    @Test
    void everyAcceptedAuthorityIsAReadAuthority() {
        assertTrue(accepted().stream().noneMatch(name -> name.endsWith(":write")));
    }
}
