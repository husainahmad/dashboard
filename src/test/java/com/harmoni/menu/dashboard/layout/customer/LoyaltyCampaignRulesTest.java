package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.dto.LoyaltyCampaignDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoyaltyCampaignRulesTest {

    @Test
    void statusKey_isLowerCaseAndSafeForCss() {
        assertEquals("active", LoyaltyCampaignRules.statusKey("ACTIVE"));
        assertEquals("fixed-amount", LoyaltyCampaignRules.statusKey("FIXED AMOUNT"));
        assertEquals("unknown", LoyaltyCampaignRules.statusKey(null));
        assertEquals("unknown", LoyaltyCampaignRules.statusKey("  "));
    }

    @Test
    void percentageInRange_acceptsOnlyValuesAboveZeroUpToHundred() {
        assertFalse(LoyaltyCampaignRules.percentageInRange(null));
        assertFalse(LoyaltyCampaignRules.percentageInRange(BigDecimal.ZERO));
        assertFalse(LoyaltyCampaignRules.percentageInRange(new BigDecimal("-1")));
        assertTrue(LoyaltyCampaignRules.percentageInRange(new BigDecimal("1")));
        assertTrue(LoyaltyCampaignRules.percentageInRange(new BigDecimal("100")));
        assertFalse(LoyaltyCampaignRules.percentageInRange(new BigDecimal("100.01")));
    }

    @Test
    void amountValid_acceptsOnlyPositiveAmounts() {
        assertFalse(LoyaltyCampaignRules.amountValid(null));
        assertFalse(LoyaltyCampaignRules.amountValid(BigDecimal.ZERO));
        assertTrue(LoyaltyCampaignRules.amountValid(new BigDecimal("0.01")));
    }

    @Test
    void thresholdValid_requiresAtLeastOnePaidOrder() {
        assertFalse(LoyaltyCampaignRules.thresholdValid(null));
        assertFalse(LoyaltyCampaignRules.thresholdValid(0));
        assertTrue(LoyaltyCampaignRules.thresholdValid(1));
    }

    @Test
    void dateRangeValid_acceptsOpenRangesAndRejectsReversedDates() {
        LocalDate first = LocalDate.of(2026, 1, 1);
        LocalDate last = LocalDate.of(2026, 2, 1);

        assertTrue(LoyaltyCampaignRules.dateRangeValid(null, last));
        assertTrue(LoyaltyCampaignRules.dateRangeValid(first, null));
        assertTrue(LoyaltyCampaignRules.dateRangeValid(first, first));
        assertTrue(LoyaltyCampaignRules.dateRangeValid(first, last));
        assertFalse(LoyaltyCampaignRules.dateRangeValid(last, first));
    }

    @Test
    void matches_searchesCodeAndNameCaseInsensitively() {
        LoyaltyCampaignDto campaign = LoyaltyCampaignDto.builder()
                .code("SUMMER10")
                .name("Summer Reward")
                .build();

        assertTrue(LoyaltyCampaignRules.matches(campaign, null));
        assertTrue(LoyaltyCampaignRules.matches(campaign, " "));
        assertTrue(LoyaltyCampaignRules.matches(campaign, "summer"));
        assertTrue(LoyaltyCampaignRules.matches(campaign, "10"));
        assertFalse(LoyaltyCampaignRules.matches(campaign, "winter"));
    }

    @Test
    void discountText_formatsPercentageAndFixedAmounts() {
        assertEquals("10%", LoyaltyCampaignRules.discountText(
                LoyaltyCampaignRules.PERCENTAGE, new BigDecimal("10.00")));
        assertEquals("12.5%", LoyaltyCampaignRules.discountText(
                LoyaltyCampaignRules.PERCENTAGE, new BigDecimal("12.50")));
        assertEquals("-", LoyaltyCampaignRules.discountText(
                LoyaltyCampaignRules.FIXED_AMOUNT, null));
        assertTrue(LoyaltyCampaignRules.discountText(
                LoyaltyCampaignRules.FIXED_AMOUNT, new BigDecimal("5000")).startsWith("Rp"));
    }
}