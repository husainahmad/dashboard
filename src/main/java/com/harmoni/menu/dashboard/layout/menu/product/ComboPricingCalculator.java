package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.TierDto;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Computes the illustrative combo price range from the combo SKU's tier price
 * and the extra charges configured on eligible components.
 *
 * <p>The base price is taken from the first populated SKU at the first tier, so
 * it stays aligned with the SKU &amp; Pricing grid. Extra charges apply once per
 * selected component line.</p>
 */
public final class ComboPricingCalculator {

    public static final String ISSUE_BASE_PRICE = "validation.combo.basePrice";
    public static final String ISSUE_GROUPS_REQUIRED = "validation.combo.groups.required";
    public static final String ISSUE_GROUP_NAME = "validation.combo.group.name";
    public static final String ISSUE_GROUP_RANGE = "validation.combo.group.range";
    public static final String ISSUE_GROUP_EMPTY = "validation.combo.group.empty";
    public static final String ISSUE_MAX_EXCEEDS_ITEMS = "validation.combo.group.maxExceedsItems";
    public static final String ISSUE_MIN_EXCEEDS_ITEMS = "validation.combo.group.minExceedsItems";
    public static final String ISSUE_EXTRA_CHARGE = "validation.combo.component.extraCharge";
    public static final String ISSUE_QUANTITY = "validation.combo.component.quantity";
    public static final String ISSUE_COMPONENT_REF = "validation.combo.component.ref";

    private ComboPricingCalculator() {
    }

    /**
     * Resolves the range from live SKU rows, tiers, and combo groups.
     */
    public static ComboPriceRange calculate(List<SkuTreeItem> skus, List<TierDto> tiers,
                                            List<ComboGroupDraft> groups) {
        double basePrice = 0;
        String tierName = null;
        if (tiers != null && !tiers.isEmpty()) {
            TierDto tier = tiers.stream()
                    .filter(java.util.Objects::nonNull)
                    .filter(candidate -> candidate.getId() != null && candidate.getId() > 0)
                    .findFirst()
                    .orElseGet(() -> tiers.stream()
                            .filter(java.util.Objects::nonNull)
                            .findFirst()
                            .orElse(null));
            tierName = tier == null ? null : tier.getName();
            Integer tierId = tier == null ? null : tier.getId();
            if (tierId != null && skus != null) {
                basePrice = skus.stream()
                        .filter(sku -> sku != null && sku.getTierPrices() != null)
                        .map(sku -> sku.getTierPrices().get(tierId))
                        .filter(price -> price != null && price > 0)
                        .findFirst()
                        .orElse(0.0);
            }
        }
        return calculate(basePrice, tierName, groups);
    }

    /**
     * Computes the range from an explicit base price and combo groups.
     */
    public static ComboPriceRange calculate(double basePrice, String tierName,
                                            List<ComboGroupDraft> groups) {
        List<String> issues = new ArrayList<>();
        List<ComboGroupDraft> safeGroups = groups == null ? List.of() : groups;

        if (basePrice <= 0) {
            issues.add(ISSUE_BASE_PRICE);
        }
        if (safeGroups.isEmpty()) {
            issues.add(ISSUE_GROUPS_REQUIRED);
            return new ComboPriceRange(basePrice, 0, 0, tierName, issues);
        }

        double minExtra = 0;
        double maxExtra = 0;
        for (ComboGroupDraft group : safeGroups) {
            validateGroup(group, issues);

            List<ComboComponentDraft> components = group == null || group.getComponents() == null
                    ? List.of()
                    : group.getComponents();
            int minPicks = group == null ? 0 : Math.min(group.effectiveMinSelect(), components.size());
            int maxPicks = group == null ? 0 : Math.min(Math.max(0, group.getMaxSelect()), components.size());
            minExtra += sumCheapest(components, minPicks);
            maxExtra += sumMostExpensive(components, maxPicks);
        }

        if (!issues.isEmpty()) {
            return new ComboPriceRange(basePrice, 0, 0, tierName, issues);
        }
        return new ComboPriceRange(basePrice, basePrice + minExtra, basePrice + maxExtra, tierName, issues);
    }

    /**
     * @return {@code true} when the groups can be saved as a combo definition
     */
    public static boolean isValid(ComboPriceRange range) {
        return range != null && range.isComplete();
    }

    private static void validateGroup(ComboGroupDraft group, List<String> issues) {
        if (group == null) {
            issues.add(ISSUE_GROUP_EMPTY);
            return;
        }
        if (group.getName() == null || group.getName().isBlank()) {
            issues.add(ISSUE_GROUP_NAME);
        }
        if (group.getMinSelect() < 0
                || group.getMaxSelect() < 1
                || group.getMinSelect() > group.getMaxSelect()
                || (group.isRequired() && group.getMinSelect() < 1)) {
            issues.add(ISSUE_GROUP_RANGE);
        }

        List<ComboComponentDraft> components = group.getComponents() == null
                ? List.of()
                : group.getComponents();
        if (components.isEmpty()) {
            issues.add(ISSUE_GROUP_EMPTY);
            return;
        }
        if (group.effectiveMinSelect() > components.size()) {
            issues.add(ISSUE_MIN_EXCEEDS_ITEMS);
        }
        if (group.getMaxSelect() > components.size()) {
            issues.add(ISSUE_MAX_EXCEEDS_ITEMS);
        }
        for (ComboComponentDraft component : components) {
            if (component.getExtraCharge() < 0) {
                issues.add(ISSUE_EXTRA_CHARGE);
            }
            if (component.getQuantity() < 1) {
                issues.add(ISSUE_QUANTITY);
            }
            if (component.getProductId() == null || component.getSkuId() == null) {
                issues.add(ISSUE_COMPONENT_REF);
            }
        }
    }

    private static double sumCheapest(List<ComboComponentDraft> components, int picks) {
        if (picks <= 0) {
            return 0;
        }
        return components.stream()
                .map(ComboComponentDraft::getExtraCharge)
                .sorted(Comparator.naturalOrder())
                .limit(picks)
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    private static double sumMostExpensive(List<ComboComponentDraft> components, int picks) {
        if (picks <= 0) {
            return 0;
        }
        return components.stream()
                .map(ComboComponentDraft::getExtraCharge)
                .sorted(Comparator.reverseOrder())
                .limit(picks)
                .mapToDouble(Double::doubleValue)
                .sum();
    }
}
