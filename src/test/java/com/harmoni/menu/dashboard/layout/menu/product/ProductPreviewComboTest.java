package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.CategoryDto;
import com.harmoni.menu.dashboard.dto.ProductDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductPreviewComboTest {

    @Test
    void comboPreviewShowsBadgeCompositionAndPriceRange() {
        ProductPreview preview = new ProductPreview();
        List<ComboGroupDraft> groups = ComboPricingCalculatorTest.exampleGroups();
        ComboPriceRange range = ComboPricingCalculator.calculate(35_000, "Retail", groups);

        preview.updatePreview(product("Paket Ayam"), List.of(sku(35_000)), List.of(tier(1, "Retail")),
                List.of(), ProductType.COMBO, groups, range);

        String text = text(preview);
        assertTrue(text.contains("Paket Ayam"));
        assertTrue(text.contains("Combos"));
        assertTrue(text.contains(Messages.get("preview.combo.badge")));
        assertTrue(text.contains("Main"));
        assertTrue(text.contains("Drinks"));
        assertTrue(text.contains("Extras"));
        assertTrue(text.contains(Messages.get("combo.rule.exactly", 1)));
        assertTrue(text.contains(Messages.get("combo.group.optionsAvailable", 3)));
        assertTrue(text.contains("Rp35.000"), "base/min price");
        assertTrue(text.contains("Rp43.000"), "maximum possible price");
        assertTrue(text.contains(Messages.get("preview.combo.minPrice")));
        assertTrue(text.contains(Messages.get("preview.combo.maxPrice")));
        assertTrue(text.contains(Messages.get("preview.combo.maxExtraCharge")));
        assertTrue(text.contains("Rp8.000"), "maximum extra charge across the combo");
    }

    @Test
    void comboPreviewShowsIncompleteMessageWithoutValidRange() {
        ProductPreview preview = new ProductPreview();
        List<ComboGroupDraft> groups = ComboPricingCalculatorTest.exampleGroups();
        ComboPriceRange range = ComboPricingCalculator.calculate(0, "Retail", groups);

        preview.updatePreview(product("Paket Ayam"), List.of(), List.of(tier(1, "Retail")),
                List.of(), ProductType.COMBO, groups, range);

        assertTrue(text(preview).contains(Messages.get("preview.combo.incomplete")));
    }

    @Test
    void simplePreviewDoesNotShowComboSectionsAfterAComboPreview() {
        ProductPreview preview = new ProductPreview();
        List<ComboGroupDraft> groups = ComboPricingCalculatorTest.exampleGroups();
        ComboPriceRange range = ComboPricingCalculator.calculate(35_000, "Retail", groups);
        preview.updatePreview(product("Paket Ayam"), List.of(sku(35_000)), List.of(tier(1, "Retail")),
                List.of(), ProductType.COMBO, groups, range);

        preview.updatePreview(product("Americano"), List.of(sku(20_000)), List.of(tier(1, "Retail")),
                List.of(), ProductType.SIMPLE, groups, range);

        String text = text(preview);
        assertFalse(text.contains(Messages.get("preview.combo.badge")));
        assertFalse(text.contains("Rp43.000"));
        assertTrue(text.contains("Rp20.000"));
    }

    private static ProductDto product(String name) {
        ProductDto product = new ProductDto();
        product.setName(name);
        CategoryDto category = new CategoryDto();
        category.setName("Combos");
        product.setCategoryDto(category);
        return product;
    }

    private static SkuTreeItem sku(double price) {
        Map<Integer, Double> prices = new HashMap<>();
        prices.put(1, price);
        return SkuTreeItem.builder().skuName("COMBO-001").tierPrices(prices).build();
    }

    private static TierDto tier(int id, String name) {
        TierDto tier = new TierDto();
        tier.setId(id);
        tier.setName(name);
        return tier;
    }

    private static String text(Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }
}
