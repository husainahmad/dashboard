package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.layout.MainLayout;
import com.harmoni.menu.dashboard.layout.ai.AiContextProvider;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.layout.security.RequiresPermission;
import com.harmoni.menu.dashboard.layout.util.Css;
import com.harmoni.menu.dashboard.layout.util.Permissions;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientCustomerService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientCustomerService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import lombok.RequiredArgsConstructor;

/** Route for configuring recurring paid-order loyalty campaigns. */
@RequiredArgsConstructor
@RequiresPermission({Permissions.CUSTOMER_READ, Permissions.CUSTOMER_WRITE})
@Route(value = "loyalty", layout = MainLayout.class)
@PageTitle("Loyalty | POSHarmoni")
public class LoyaltyLayout extends VerticalLayout implements AiContextProvider {

    private final AsyncRestClientCustomerService asyncRestClientCustomerService;
    private final AsyncRestClientOrganizationService asyncRestClientOrganizationService;
    private final RestClientCustomerService restClientCustomerService;
    private final AccessService accessService;
    private final AuthorizationService authorizationService;

    private LoyaltyView currentView;

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        addClassName(Css.LIST_VIEW);
        if (currentView == null) {
            currentView = new LoyaltyView(asyncRestClientCustomerService, restClientCustomerService,
                    asyncRestClientOrganizationService, accessService, authorizationService);
            add(currentView);
        }
        setSizeFull();
    }

    @Override
    public AiPageContext aiPageContext() {
        return currentView == null ? null : currentView.aiPageContext();
    }
}