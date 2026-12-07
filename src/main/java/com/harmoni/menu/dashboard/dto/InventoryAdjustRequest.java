package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Request body for a manual stock adjustment.
 */
@Data
public class InventoryAdjustRequest {

    private Integer storeId;
    private String itemType;
    private Integer itemId;
    private String mode;
    private BigDecimal quantity;
    private String reason;
    private String note;
}
