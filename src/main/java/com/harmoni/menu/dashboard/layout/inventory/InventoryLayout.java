package com.harmoni.menu.dashboard.layout.inventory;

import com.harmoni.menu.dashboard.layout.MainLayout;
import com.harmoni.menu.dashboard.layout.security.RequiresPermission;
import com.harmoni.menu.dashboard.layout.util.Css;
import com.harmoni.menu.dashboard.layout.util.Permissions;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientInventoryService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientInventoryService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import lombok.RequiredArgsConstructor;

/**
 * Route ({@code /inventory}) for per-store stock administration.
 */
@RequiredArgsConstructor
@RequiresPermission({Permissions.INVENTORY_READ, Permissions.CATALOG_READ, Permissions.RBAC_MANAGE})
@Route(value = "inventory", layout = MainLayout.class)
@PageTitle("Inventory | POSHarmoni")
public class InventoryLayout extends VerticalLayout {

    private final AsyncRestClientInventoryService asyncRestClientInventoryService;
    private final RestClientInventoryService restClientInventoryService;
    private final AsyncRestClientOrganizationService asyncRestClientOrganizationService;
    private final AccessService accessService;
    private final AuthorizationService authorizationService;

    private InventoryView currentView;

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        addClassName(Css.LIST_VIEW);
        if (currentView == null) {
            currentView = new InventoryView(asyncRestClientInventoryService, restClientInventoryService,
                    asyncRestClientOrganizationService, accessService, authorizationService);
            add(currentView);
        }
        setSizeFull();
    }
}
