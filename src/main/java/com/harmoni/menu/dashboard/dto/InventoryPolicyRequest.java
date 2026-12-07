package com.harmoni.menu.dashboard.dto;

import lombok.Data;

/**
 * Request body for the store-level oversell policy.
 */
@Data
public class InventoryPolicyRequest {

    private Integer storeId;
    private String policy;
}
