package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.layout.enums.ProductItemType;
import com.harmoni.menu.dashboard.layout.util.Permissions;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientMenuService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientMenuService;
import com.harmoni.menu.dashboard.support.UiTestSupport;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ProductListToolbarTest {

    @Test
    void toolbarOffersResetExpandAndCollapseActions() {
        ProductListView view = view();

        HorizontalToolbar toolbar = toolbar(view);

        assertNotNull(toolbar.reset);
        assertNotNull(toolbar.expandAll);
        assertNotNull(toolbar.collapseAll);
        assertEquals(Messages.get("action.resetFilters"), toolbar.reset.getElement().getAttribute("aria-label"));
        assertEquals(Messages.get("action.expandAll"), toolbar.expandAll.getElement().getAttribute("aria-label"));
        assertEquals(Messages.get("action.collapseAll"), toolbar.collapseAll.getElement().getAttribute("aria-label"));
    }

    @Test
    void comboProductRowCarriesAComboBadge() {
        ProductListView view = view();
        ProductTreeItem combo = ProductTreeItem.builder()
                .id("product|1")
                .productId(1)
                .name("Paket Hemat")
                .categoryName("Combos")
                .productItemType(ProductItemType.PRODUCT)
                .type(ProductType.COMBO)
                .build();

        Component nameCell = view.applyNameLabelForTest(combo);

        assertTrue(text(nameCell).contains(Messages.get("product.comboBadge")),
                "combo products must be distinguishable from simple ones without expanding");
    }

    @Test
    void simpleProductRowHasNoComboBadge() {
        ProductListView view = view();
        ProductTreeItem simple = ProductTreeItem.builder()
                .id("product|2")
                .productId(2)
                .name("Es Teh")
                .categoryName("Drinks")
                .productItemType(ProductItemType.PRODUCT)
                .type(ProductType.SIMPLE)
                .build();

        Component nameCell = view.applyNameLabelForTest(simple);

        assertTrue(!text(nameCell).contains(Messages.get("product.comboBadge")));
    }

    private static ProductListView view() {
        return new ProductListView(mock(AsyncRestClientMenuService.class),
                mock(RestClientMenuService.class), UiTestSupport.authorization(Permissions.MENU_VIEW));
    }

    private static HorizontalToolbar toolbar(ProductListView view) {
        Component root = view.getToolbarComponent();
        return new HorizontalToolbar(
                buttonByAriaOrText(root, "toolbar-reset-filters", Messages.get("action.resetFilters")),
                buttonByAriaOrText(root, "toolbar-grid-action", Messages.get("action.expandAll")),
                buttonByAriaOrText(root, "toolbar-grid-action", Messages.get("action.collapseAll")));
    }

    private static Button buttonByAriaOrText(Component root, String className, String ariaLabel) {
        for (Component component : UiTestSupport.descendants(root)) {
            if (component instanceof Button button
                    && button.getClassNames().contains(className)
                    && ariaLabel.equals(button.getElement().getAttribute("aria-label"))) {
                return button;
            }
        }
        return null;
    }

    private static String text(Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }

    private record HorizontalToolbar(Button reset, Button expandAll, Button collapseAll) {
    }
}
