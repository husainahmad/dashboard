package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class LoyaltyRewardDto {

    private String code;
    private long campaignId;
    private String campaignName;
    private String discountType;
    private BigDecimal discountValue;
    private Instant expiresAt;
    private String status;
}
