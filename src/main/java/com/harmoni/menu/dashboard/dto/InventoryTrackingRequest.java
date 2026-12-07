package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Request body for enabling or updating item tracking.
 */
@Data
public class InventoryTrackingRequest {

    private Integer storeId;
    private String itemType;
    private Integer itemId;
    private Boolean tracked;
    private BigDecimal quantity;
    private BigDecimal reorderLevel;
    private Boolean allowBackorder;
}
