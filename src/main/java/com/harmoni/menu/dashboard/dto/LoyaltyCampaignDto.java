package com.harmoni.menu.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** A recurring paid-order loyalty campaign shown in the dashboard. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoyaltyCampaignDto {

    private Long id;
    private String code;
    private String name;
    private Integer brandId;
    private String discountType;
    private BigDecimal discountValue;
    private int threshold;
    private Instant startAt;
    private Instant endAt;
    private String status;
}
