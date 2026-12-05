package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * A sale recorded for a customer by the customer service
 * ({@code /api/v1/customers/{id}/transactions}). The customer service owns this
 * history, so the dashboard only reads it.
 */
@Data
public class CustomerTransactionDto implements Serializable {

    private Long id;

    private Integer orderId;

    private Long customerId;

    private Integer storeId;

    private BigDecimal totalAmount;

    private Date paidAt;

    private List<CustomerTransactionItemDto> items;
}
