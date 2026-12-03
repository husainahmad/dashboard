package com.harmoni.menu.dashboard.layout.util;

import com.harmoni.menu.dashboard.dto.report.OrderVolumeReportDto;
import com.harmoni.menu.dashboard.dto.report.SettlementReportDto;
import com.harmoni.menu.dashboard.dto.report.TopProductReportDto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes the facts the dashboard shows, so the AI agent can quote them instead
 * of estimating. The values are plain arithmetic over the loaded reports and are
 * passed to the agent as {@code deterministicInsights} in the page context.
 */
public final class DashboardInsightRules {

    private DashboardInsightRules() {
    }

    /**
     * Builds the deterministic insight map for the operational dashboard.
     *
     * @param settlement the settlement totals, may be {@code null}
     * @param topProducts the ranked products, may be empty
     * @param orderVolume the peak/off-peak split, may be {@code null}
     * @param attention the attention signals already computed for the dashboard
     * @return an ordered map of insight key to a display-ready value
     */
    public static Map<String, Object> evaluate(SettlementReportDto settlement,
                                               List<TopProductReportDto> topProducts,
                                               OrderVolumeReportDto orderVolume,
                                               List<DashboardAttentionRules.Signal> attention) {
        Map<String, Object> insights = new LinkedHashMap<>();
        if (settlement != null) {
            addSettlement(insights, settlement);
        }
        addOrderVolume(insights, orderVolume);
        addTopProduct(insights, topProducts);
        addAttention(insights, attention);
        return insights;
    }

    private static void addSettlement(Map<String, Object> insights, SettlementReportDto settlement) {
        BigDecimal sales = settlement.getTotalSales();
        int orders = settlement.getTotalOrders();
        String average = InsightValues.average(sales, orders);
        if (average != null) {
            insights.put("averageOrderValue", average);
        }
        addRate(insights, "refundRateOfSales", settlement.getTotalRefunds(), sales);
        addRate(insights, "discountRateOfSales", settlement.getTotalDiscounts(), sales);
        if (sales != null) {
            insights.put("totalSales", InsightValues.money(sales));
        }
        insights.put("totalOrders", orders);
    }

    private static void addOrderVolume(Map<String, Object> insights, OrderVolumeReportDto orderVolume) {
        if (orderVolume == null) {
            return;
        }
        int peak = InsightValues.intOrZero(orderVolume.getPeakTimeOrders());
        int offPeak = InsightValues.intOrZero(orderVolume.getNonPeakTimeOrders());
        int total = peak + offPeak;
        if (total > 0) {
            insights.put("peakHourOrderShare", InsightValues.percent(peak, total));
        }
    }

    private static void addTopProduct(Map<String, Object> insights,
                                      List<TopProductReportDto> topProducts) {
        if (topProducts == null || topProducts.isEmpty()) {
            return;
        }
        int totalUnits = topProducts.stream().mapToInt(DashboardInsightRules::unitsOf).sum();
        TopProductReportDto top = topProducts.stream()
                .max(Comparator.comparingInt(DashboardInsightRules::unitsOf))
                .orElse(null);
        if (top != null && totalUnits > 0) {
            String share = InsightValues.percent(unitsOf(top), totalUnits);
            insights.put("topProductShareOfListedUnits",
                    share + " of the listed top-product units (" + top.getProductName() + ")");
        }
    }

    private static void addAttention(Map<String, Object> insights,
                                     List<DashboardAttentionRules.Signal> attention) {
        if (attention == null) {
            return;
        }
        for (DashboardAttentionRules.Signal signal : attention) {
            if (signal == null || signal.type() == null) {
                continue;
            }
            switch (signal.type()) {
                case UNPAID_ORDERS -> insights.put("unpaidOrders", signal.count());
                case EXPIRING_PROMOTIONS -> insights.put("promotionsExpiringSoon", signal.count());
                default -> {
                    // Refund and discount signals are already covered by the rates above.
                }
            }
        }
    }

    private static void addRate(Map<String, Object> insights, String key,
                                BigDecimal part, BigDecimal whole) {
        String rate = InsightValues.percent(part, whole);
        if (rate != null) {
            insights.put(key, rate);
        }
    }

    private static int unitsOf(TopProductReportDto product) {
        return product == null || product.getQuantitySold() == null ? 0 : product.getQuantitySold();
    }
}
