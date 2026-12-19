package com.harmoni.menu.dashboard.layout.menu.product;

import java.util.List;

/**
 * Illustrative price range derived from a combo's SKU base price and the extra
 * charges of its eligible components.
 *
 * @param basePrice  combo SKU price at the reference tier
 * @param minPrice   lowest possible selling price, or {@code 0} when incomplete
 * @param maxPrice   highest possible selling price, or {@code 0} when incomplete
 * @param tierName   reference price tier name, if known
 * @param issues     message keys describing anything that prevents calculation
 */
public record ComboPriceRange(double basePrice,
                              double minPrice,
                              double maxPrice,
                              String tierName,
                              List<String> issues) {

    public ComboPriceRange {
        issues = issues == null ? List.of() : List.copyOf(issues);
    }

    public boolean isComplete() {
        return issues.isEmpty();
    }

    public boolean hasBasePrice() {
        return basePrice > 0;
    }
}
