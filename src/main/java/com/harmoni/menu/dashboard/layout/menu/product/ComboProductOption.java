package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.model.ProductType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A selectable component product offered by the component selector.
 *
 * @param productId    product id
 * @param skuId        primary SKU id
 * @param name         product name
 * @param sku          primary SKU name
 * @param categoryName category display name
 * @param tierPrices   SKU prices keyed by tier id
 * @param imageUrl     product image URL, may be {@code null}
 * @param type         product type; only {@link ProductType#SIMPLE} may be picked
 */
public record ComboProductOption(Integer productId,
                                 Integer skuId,
                                 String name,
                                 String sku,
                                 String categoryName,
                                 Map<Integer, Double> tierPrices,
                                 String imageUrl,
                                 ProductType type) {

    public ComboProductOption {
        tierPrices = tierPrices == null
                ? Map.of()
                : java.util.Collections.unmodifiableMap(new LinkedHashMap<>(tierPrices));
    }

    public boolean isSimple() {
        return type == null || type == ProductType.SIMPLE;
    }

    /**
     * @param tierId price tier to look up
     * @return the SKU price for the tier, or {@code null} when the SKU has no price there
     */
    public Double priceForTier(Integer tierId) {
        return tierId == null ? null : tierPrices.get(tierId);
    }
}
