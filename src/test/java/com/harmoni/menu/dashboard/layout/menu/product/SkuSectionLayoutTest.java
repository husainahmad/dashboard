package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.SkuDto;
import com.harmoni.menu.dashboard.dto.SkuTierPriceDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkuSectionLayoutTest {

    @Test
    void simpleModeOffersAddSkuAndRemovesRowsOnlyWhenMoreThanOneExists() {
        SkuSection section = new SkuSection(tiers(), new Delegate());

        section.load(List.of(sku("Regular", 15_000)));
        assertTrue(buttons(section.getLayout(), "sku-add-button").size() == 1,
                "simple products need the Add SKU action");
        assertEquals(0, removeButtons(section.getLayout()).size(),
                "the only SKU must not offer a delete button that would just reject the click");

        section.addSku(sku("Large", 20_000));
        assertEquals(2, removeButtons(section.getLayout()).size(),
                "once a second variant exists each row can be removed");
        assertEquals(2, buttonsWithClass(section.getLayout(), "sku-card-title").size(),
                "each variant card carries its own title");
    }

    @Test
    void comboModeLocksTheEditorToASingleBaseSku() {
        SkuSection section = new SkuSection(tiers(), new Delegate());
        section.setComboMode(true);
        section.load(List.of(sku("Regular", 15_000)));

        assertTrue(text(section.getLayout()).contains(Messages.get("sku.combo.title")));
        assertTrue(text(section.getLayout()).contains(Messages.get("sku.combo.hint")));
        assertTrue(buttons(section.getLayout(), "sku-add-button").isEmpty(),
                "a combo can only have one base SKU, so adding another must not be offered");
        assertTrue(removeButtons(section.getLayout()).isEmpty(),
                "the base SKU cannot be deleted");
    }

    @Test
    void switchingModesRerendersWithoutLosingThePriceEdits() {
        SkuSection section = new SkuSection(tiers(), new Delegate());
        section.load(List.of(sku("Regular", 15_000)));
        section.skuItems().get(0).getTierPrices().put(1, 17_000.0);

        section.setComboMode(true);
        section.setComboMode(false);

        assertEquals(17_000.0, section.skuItems().get(0).getTierPrices().get(1));
        assertEquals(List.of(1, 2), List.copyOf(section.skuItems().get(0).getTierPrices().keySet()));
    }

    private static List<TierDto> tiers() {
        return List.of(tier(1, "Retail"), tier(2, "Whole"));
    }

    private static TierDto tier(Integer id, String name) {
        TierDto tier = new TierDto();
        tier.setId(id);
        tier.setName(name);
        return tier;
    }

    private static SkuDto sku(String name, double price) {
        SkuDto sku = new SkuDto();
        sku.setName(name);
        SkuTierPriceDto retail = new SkuTierPriceDto();
        retail.setTierId(1);
        retail.setPrice(price);
        SkuTierPriceDto whole = new SkuTierPriceDto();
        whole.setTierId(2);
        whole.setPrice(price);
        sku.setSkuTierPriceDtos(List.of(retail, whole));
        return sku;
    }

    private static List<Button> buttons(Component root, String className) {
        List<Button> found = new ArrayList<>();
        collect(root, found, className, null);
        return found;
    }

    private static List<Component> buttonsWithClass(Component root, String className) {
        List<Component> found = new ArrayList<>();
        collectComponents(root, found, className);
        return found;
    }

    private static void collectComponents(Component root, List<Component> sink, String className) {
        for (Component child : root.getChildren().toList()) {
            if (child.getClassNames().contains(className)) {
                sink.add(child);
            }
            collectComponents(child, sink, className);
        }
    }

    private static List<Button> removeButtons(Component root) {
        List<Button> found = new ArrayList<>();
        collect(root, found, null, Messages.get("sku.remove"));
        return found;
    }

    private static void collect(Component root, List<Button> sink, String className, String ariaLabel) {
        for (Component child : root.getChildren().toList()) {
            if (child instanceof Button button) {
                boolean classMatch = className != null && button.getClassNames().contains(className);
                boolean ariaMatch = ariaLabel != null
                        && ariaLabel.equals(button.getElement().getAttribute("aria-label"));
                if (classMatch || ariaMatch) {
                    sink.add(button);
                }
            }
            collect(child, sink, className, ariaLabel);
        }
    }

    private static String text(Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }

    private static final class Delegate implements ProductFormDelegate {
        @Override
        public UI getUi() {
            return null;
        }

        @Override
        public void showNotification(String message) {
        }

        @Override
        public void showError(String message) {
        }

        @Override
        public Integer getProductId() {
            return null;
        }

        @Override
        public void onContentChanged() {
        }
    }
}
