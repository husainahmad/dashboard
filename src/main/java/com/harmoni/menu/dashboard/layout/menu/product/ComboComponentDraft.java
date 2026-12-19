package com.harmoni.menu.dashboard.layout.menu.product;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One component product inside a combo selection group, as edited in the form.
 */
@Data
public class ComboComponentDraft {

    private Integer productId;
    private Integer skuId;
    private String name;
    private String sku;
    private String imageUrl;
    private Map<Integer, Double> tierPrices = new LinkedHashMap<>();
    private int quantity = 1;
    private double extraCharge;

    public ComboComponentDraft() {
    }

    public ComboComponentDraft(ComboProductOption option) {
        this.productId = option.productId();
        this.skuId = option.skuId();
        this.name = option.name();
        this.sku = option.sku();
        this.imageUrl = option.imageUrl();
        this.tierPrices = new LinkedHashMap<>(option.tierPrices());
        this.quantity = 1;
        this.extraCharge = 0;
    }

    /**
     * @param tierId price tier to look up
     * @return the component SKU price for the tier, or {@code null} when not set
     */
    public Double priceForTier(Integer tierId) {
        return tierId == null || tierPrices == null ? null : tierPrices.get(tierId);
    }
}
