package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * One cursor page of a customer's transaction history. Pass {@code nextCursor}
 * back as {@code beforeId} to load the next page.
 */
@Data
public class CustomerTransactionPageDto implements Serializable {

    private List<CustomerTransactionDto> transactions = Collections.emptyList();

    private Long nextCursor;

    private boolean hasMore;
}
