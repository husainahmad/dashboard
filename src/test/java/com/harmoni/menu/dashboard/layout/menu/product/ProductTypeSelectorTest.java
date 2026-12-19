package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.util.Messages;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTypeSelectorTest {

    @Test
    void defaultsToSimple() {
        ProductTypeSelector selector = new ProductTypeSelector();

        assertEquals(ProductType.SIMPLE, selector.getValue());
        assertTrue(selector.buttonFor(ProductType.SIMPLE).getClassNames().contains("selected"));
        assertFalse(selector.buttonFor(ProductType.COMBO).getClassNames().contains("selected"));
    }

    @Test
    void showsTheTwoProductTypeLabels() {
        ProductTypeSelector selector = new ProductTypeSelector();

        assertEquals(Messages.get("product.type.simple"), selector.buttonFor(ProductType.SIMPLE).getText());
        assertEquals(Messages.get("product.type.combo"), selector.buttonFor(ProductType.COMBO).getText());
    }

    @Test
    void clickingComboSelectsItAndFiresTheListener() {
        ProductTypeSelector selector = new ProductTypeSelector();
        AtomicReference<ProductType> selected = new AtomicReference<>();
        selector.addTypeChangeListener(selected::set);

        selector.buttonFor(ProductType.COMBO).click();

        assertEquals(ProductType.COMBO, selector.getValue());
        assertEquals(ProductType.COMBO, selected.get());
        assertTrue(selector.buttonFor(ProductType.COMBO).getClassNames().contains("selected"));
    }
}
