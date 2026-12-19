package com.harmoni.menu.dashboard.layout.organization.tier;

import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.dto.TierTypeDto;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientMenuService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientMenuService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientOrganizationService;
import com.harmoni.menu.dashboard.support.UiTestSupport;
import com.harmoni.menu.dashboard.util.Messages;
import org.junit.jupiter.api.Test;

import java.util.Map;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class TierDetailCardTest {

    @Test
    void readOnlyCardHasNoSaveOrDiscardBar() {
        TierDetailCard card = card(false);
        card.show(row(), Map.of());

        assertNull(UiTestSupport.buttonByText(card, Messages.get("tier.saveChanges")));
        assertNull(UiTestSupport.buttonByText(card, Messages.get("tier.discard")));
    }

    @Test
    void editableCardKeepsTheActionBar() {
        TierDetailCard card = card(true);
        card.show(row(), Map.of());

        assertNotNull(UiTestSupport.buttonByText(card, Messages.get("tier.saveChanges")));
        assertNotNull(UiTestSupport.buttonByText(card, Messages.get("tier.discard")));
    }

    @Test
    void editableCardOffersBulkMarkup() {
        TierDetailCard card = card(true);
        card.show(row(), Map.of());

        Button apply = UiTestSupport.buttonByText(card, Messages.get("tier.price.applyMarkup"));
        assertNotNull(apply);
        assertTrue(apply.isVisible(), "an editor must be able to apply the bulk markup");
        assertTrue(hasVisibleText(card, Messages.get("tier.price.bulkMarkup")),
                "the bulk markup label must be visible beside its control");
    }

    @Test
    void readOnlyCardHidesBulkMarkupCompletely() {
        TierDetailCard card = card(false);
        card.show(row(), Map.of());

        Button apply = UiTestSupport.buttonByText(card, Messages.get("tier.price.applyMarkup"));
        assertFalse(apply != null && effectivelyVisible(apply),
                "read-only viewers must not see the markup control");
        assertFalse(hasVisibleText(card, Messages.get("tier.price.bulkMarkup")),
                "hiding only the input would leave a dangling 'Bulk markup' caption behind");

        for (com.vaadin.flow.component.Component component : UiTestSupport.descendants(card)) {
            if (component instanceof com.vaadin.flow.component.textfield.NumberField field
                    && field.getClassNames().contains("money-field")) {
                assertTrue(field.isReadOnly(), "price cells must be read-only without edit permission");
            }
        }
    }

    @Test
    void markupAppliesPercentageAndRoundsToWholeUnits() {
        assertEquals(11_000, TierPricePanel.markedUp(10_000, 10));
        assertEquals(9_000, TierPricePanel.markedUp(10_000, -10));
        assertEquals(0, TierPricePanel.markedUp(5_000, -100));
        assertEquals(0, TierPricePanel.markedUp(5_000, -150), "a price can never go negative");
        assertEquals(9_350, TierPricePanel.markedUp(8_500, 10));
    }

    private static boolean hasVisibleText(com.vaadin.flow.component.Component root, String text) {
        for (com.vaadin.flow.component.Component component : UiTestSupport.descendants(root)) {
            if (component instanceof Span span && text.equals(span.getText()) && effectivelyVisible(span)) {
                return true;
            }
        }
        return false;
    }

    /** A control is only visible to the operator when neither it nor any ancestor is hidden. */
    private static boolean effectivelyVisible(com.vaadin.flow.component.Component component) {
        for (com.vaadin.flow.component.Component current = component; current != null; ) {
            if (!current.isVisible()) {
                return false;
            }
            current = current.getParent().orElse(null);
        }
        return true;
    }

    private static TierDetailCard card(boolean canEdit) {
        return new TierDetailCard(mock(AsyncRestClientMenuService.class),
                mock(RestClientMenuService.class),
                mock(AsyncRestClientOrganizationService.class),
                mock(RestClientOrganizationService.class),
                () -> { }, canEdit);
    }

    private static TierRow row() {
        TierDto tier = new TierDto();
        tier.setId(1);
        tier.setName("Retail");
        tier.setBrandId(1);
        tier.setType(TierTypeDto.PRICE);
        return new TierRow(tier, 0);
    }
}
