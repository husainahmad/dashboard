package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Inventory screen payload: store policy plus the item rows.
 */
@Data
public class InventoryListDto {

    private Integer storeId;
    private String oversellPolicy;
    private List<InventoryItemDto> items = new ArrayList<>();
    private String nextCursor;
    private boolean hasMore;
}
