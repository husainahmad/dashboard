package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * One line of a {@link CustomerTransactionDto}. The customer service stores the
 * product, category and amounts needed for growth analytics, not the display name.
 */
@Data
public class CustomerTransactionItemDto implements Serializable {

    private Integer productId;

    private Integer categoryId;

    private BigDecimal amount;

    private BigDecimal discountAmount;
}
