package com.harmoni.menu.dashboard.layout.util;

import com.harmoni.menu.dashboard.dto.report.OrderVolumeReportDto;
import com.harmoni.menu.dashboard.dto.report.SettlementReportDto;
import com.harmoni.menu.dashboard.dto.report.TopProductReportDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardInsightRulesTest {

    @Test
    void computesSettlementInsights() {
        SettlementReportDto settlement = new SettlementReportDto();
        settlement.setTotalOrders(10);
        settlement.setTotalSales(new BigDecimal("4850000"));
        settlement.setTotalRefunds(new BigDecimal("97000"));
        settlement.setTotalDiscounts(new BigDecimal("485000"));

        Map<String, Object> insights = DashboardInsightRules.evaluate(
                settlement, List.of(), null, List.of());

        assertThat(insights).containsEntry("totalOrders", 10);
        assertThat((String) insights.get("averageOrderValue")).contains("485.000");
        assertThat(insights).containsEntry("refundRateOfSales", "2%");
        assertThat(insights).containsEntry("discountRateOfSales", "10%");
        assertThat((String) insights.get("totalSales")).contains("4.850.000");
    }

    @Test
    void computesPeakHourShare() {
        OrderVolumeReportDto volume = new OrderVolumeReportDto();
        volume.setPeakTimeOrders(60);
        volume.setNonPeakTimeOrders(40);

        Map<String, Object> insights = DashboardInsightRules.evaluate(
                null, List.of(), volume, List.of());

        assertThat(insights).containsEntry("peakHourOrderShare", "60%");
    }

    @Test
    void computesTopProductShare() {
        TopProductReportDto first = product("Nasi Goreng", 30);
        TopProductReportDto second = product("Mie Goreng", 20);

        Map<String, Object> insights = DashboardInsightRules.evaluate(
                null, List.of(first, second), null, List.of());

        assertThat(insights).containsEntry("topProductShareOfListedUnits",
                "60% of the listed top-product units (Nasi Goreng)");
    }

    @Test
    void surfacesAttentionCounts() {
        List<DashboardAttentionRules.Signal> attention = List.of(
                new DashboardAttentionRules.Signal(
                        DashboardAttentionRules.Type.UNPAID_ORDERS, 3, BigDecimal.ZERO),
                new DashboardAttentionRules.Signal(
                        DashboardAttentionRules.Type.EXPIRING_PROMOTIONS, 2, BigDecimal.ZERO));

        Map<String, Object> insights = DashboardInsightRules.evaluate(
                null, List.of(), null, attention);

        assertThat(insights)
                .containsEntry("unpaidOrders", 3)
                .containsEntry("promotionsExpiringSoon", 2);
    }

    @Test
    void ignoresMissingOrZeroSales() {
        SettlementReportDto zero = new SettlementReportDto();
        zero.setTotalSales(BigDecimal.ZERO);
        zero.setTotalRefunds(new BigDecimal("500"));

        Map<String, Object> insights = DashboardInsightRules.evaluate(
                zero, List.of(), null, null);

        assertThat(insights).doesNotContainKeys(
                "averageOrderValue", "refundRateOfSales", "discountRateOfSales");
    }

    private static TopProductReportDto product(String name, int units) {
        TopProductReportDto product = new TopProductReportDto();
        product.setProductName(name);
        product.setQuantitySold(units);
        return product;
    }
}
