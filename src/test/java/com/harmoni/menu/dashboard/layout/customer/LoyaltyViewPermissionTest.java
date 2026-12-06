package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.layout.util.Permissions;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientCustomerService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientCustomerService;
import com.harmoni.menu.dashboard.support.UiTestSupport;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class LoyaltyViewPermissionTest {

    @Test
    void newCampaignIsHiddenWithReadOnlyAccess() {
        Button add = addButton(Permissions.CUSTOMER_READ);

        assertNotNull(add);
        assertFalse(add.isVisible());
    }

    @Test
    void newCampaignIsShownWithCustomerWrite() {
        Button add = addButton(Permissions.CUSTOMER_WRITE);

        assertNotNull(add);
        assertTrue(add.isVisible());
    }

    @Test
    void rbacManagementAlsoEnablesCampaignCreation() {
        Button add = addButton(Permissions.RBAC_MANAGE);

        assertNotNull(add);
        assertTrue(add.isVisible());
    }

    private static Button addButton(String... permissions) {
        LoyaltyView view = new LoyaltyView(
                mock(AsyncRestClientCustomerService.class),
                mock(RestClientCustomerService.class),
                mock(AsyncRestClientOrganizationService.class),
                mock(AccessService.class),
                UiTestSupport.authorization(permissions));
        return UiTestSupport.buttonByText(view, Messages.get("loyalty.new"));
    }
}