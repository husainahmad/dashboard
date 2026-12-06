package com.harmoni.menu.dashboard.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class LoyaltyProgressDto {

    private long campaignId;
    private String campaignName;
    private int paidCount;
    private int threshold;
    private Instant lastRewardAt;
}
