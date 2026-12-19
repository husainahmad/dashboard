package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.TierDto;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComboPricingCalculatorTest {

    @Test
    void exampleComboRangesFromBaseToBasePlusSelectedExtras() {
        ComboPriceRange range = ComboPricingCalculator.calculate(35_000, "Retail", exampleGroups());

        assertTrue(range.isComplete());
        assertEquals(35_000, range.minPrice());
        assertEquals(43_000, range.maxPrice());
        assertEquals("Retail", range.tierName());
    }

    @Test
    void optionalGroupsCanContributeNothingToTheMinimum() {
        ComboGroupDraft optional = group("Add-ons", false, 0, 2,
                component("Fries", 2_000), component("Nugget", 5_000), component("Rings", 1_000));

        ComboPriceRange range = ComboPricingCalculator.calculate(20_000, "Retail", List.of(optional));

        assertEquals(20_000, range.minPrice());
        assertEquals(27_000, range.maxPrice());
    }

    @Test
    void requiredGroupsForceTheCheapestPickIntoTheMinimum() {
        ComboGroupDraft required = group("Drinks", true, 1, 2,
                component("Tea", 0), component("Lemon", 3_000), component("Milo", 5_000));

        ComboPriceRange range = ComboPricingCalculator.calculate(10_000, "Retail", List.of(required));

        assertEquals(10_000, range.minPrice());
        assertEquals(18_000, range.maxPrice());
    }

    @Test
    void basePriceComesFromTheFirstPopulatedSkuAtTheFirstTier() {
        SkuTreeItem empty = SkuTreeItem.builder().skuName("Draft").tierPrices(new HashMap<>()).build();
        Map<Integer, Double> prices = new HashMap<>();
        prices.put(1, 35_000.0);
        prices.put(2, 40_000.0);
        SkuTreeItem populated = SkuTreeItem.builder().skuName("COMBO-001").tierPrices(prices).build();

        ComboPriceRange range = ComboPricingCalculator.calculate(
                List.of(empty, populated),
                List.of(tier(1, "Retail"), tier(2, "Wholesale")),
                exampleGroups());

        assertTrue(range.isComplete());
        assertEquals(35_000, range.basePrice());
        assertEquals("Retail", range.tierName());
    }

    @Test
    void missingBasePriceMakesTheRangeIncomplete() {
        ComboPriceRange range = ComboPricingCalculator.calculate(0, "Retail", exampleGroups());

        assertFalse(range.isComplete());
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_BASE_PRICE));
    }

    @Test
    void emptyCompositionIsReported() {
        ComboPriceRange range = ComboPricingCalculator.calculate(35_000, "Retail", List.of());

        assertFalse(range.isComplete());
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_GROUPS_REQUIRED));
    }

    @Test
    void invalidGroupRulesAreReported() {
        ComboGroupDraft invalid = group("", true, 0, 5,
                component("Tea", -1), component("Milo", 0));
        invalid.getComponents().get(0).setQuantity(0);

        ComboPriceRange range = ComboPricingCalculator.calculate(10_000, "Retail", List.of(invalid));

        assertFalse(range.isComplete());
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_GROUP_NAME));
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_GROUP_RANGE));
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_MAX_EXCEEDS_ITEMS));
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_EXTRA_CHARGE));
        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_QUANTITY));
    }

    @Test
    void emptyGroupIsReported() {
        ComboGroupDraft empty = group("Sides", false, 0, 1);

        ComboPriceRange range = ComboPricingCalculator.calculate(10_000, "Retail", List.of(empty));

        assertTrue(range.issues().contains(ComboPricingCalculator.ISSUE_GROUP_EMPTY));
    }

    // ------------------------------------------------------------- helpers

    static List<ComboGroupDraft> exampleGroups() {
        ComboGroupDraft main = group("Main", true, 1, 1,
                component("Ayam Goreng", 0), component("Ayam Bakar", 0), component("Ayam Crispy", 0));
        ComboGroupDraft drinks = group("Drinks", true, 1, 2,
                component("Es Teh", 0), component("Lemon Tea", 3_000), component("Milo", 5_000));
        ComboGroupDraft extras = group("Extras", false, 0, 2,
                component("Fries", 0), component("Onion Rings", 0), component("Nugget", 0));
        return List.of(main, drinks, extras);
    }

    static ComboGroupDraft group(String name, boolean required, int min, int max,
                                 ComboComponentDraft... components) {
        ComboGroupDraft group = new ComboGroupDraft();
        group.setName(name);
        group.setRequired(required);
        group.setMinSelect(min);
        group.setMaxSelect(max);
        group.setComponents(new java.util.ArrayList<>(List.of(components)));
        return group;
    }

    static ComboComponentDraft component(String name, double extra) {
        ComboComponentDraft component = new ComboComponentDraft();
        component.setProductId(name.hashCode());
        component.setSkuId(name.hashCode() + 1000);
        component.setName(name);
        component.setSku("SKU-" + name);
        component.setExtraCharge(extra);
        return component;
    }

    private static TierDto tier(int id, String name) {
        TierDto tier = new TierDto();
        tier.setId(id);
        tier.setName(name);
        return tier;
    }
}
