package com.harmoni.menu.dashboard.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductComboGroupItemDto {
    private Integer id;

    @NotNull(message = "validation.combo.item.componentProductId.NotNull")
    private Integer componentProductId;

    @NotNull(message = "validation.combo.item.componentSkuId.NotNull")
    private Integer componentSkuId;

    private Integer defaultQty;
    private Integer minQty;
    private Integer maxQty;
    private Integer sortOrder;

    private String componentProductName;
    private String componentSkuName;
    private BigDecimal componentSkuPrice;
    private BigDecimal extraCharge;
}