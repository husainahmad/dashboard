package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * One row of the stock movement ledger.
 */
@Data
public class StockMovementDto {

    private Long id;
    private Integer storeId;
    private String itemType;
    private Integer itemId;
    private String movementType;
    private BigDecimal quantityDelta;
    private BigDecimal quantityAfter;
    private String referenceType;
    private String referenceId;
    private String reason;
    private String note;
    private Date createdAt;
    private String createdBy;
}
