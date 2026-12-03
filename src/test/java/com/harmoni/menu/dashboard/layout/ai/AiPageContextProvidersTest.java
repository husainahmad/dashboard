package com.harmoni.menu.dashboard.layout.ai;

import com.harmoni.menu.dashboard.layout.customer.CustomerView;
import com.harmoni.menu.dashboard.layout.menu.category.CategoryView;
import com.harmoni.menu.dashboard.layout.menu.product.ProductListView;
import com.harmoni.menu.dashboard.layout.menu.promotion.PromotionListView;
import com.harmoni.menu.dashboard.layout.report.OrderVolumeReportView;
import com.harmoni.menu.dashboard.layout.report.SettlementReportView;
import com.harmoni.menu.dashboard.dto.report.OrderVolumeReportDto;
import com.harmoni.menu.dashboard.dto.report.SettlementReportDto;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.util.Messages;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AiPageContextProvidersTest {

    private final AuthorizationService authorizationService = mock(AuthorizationService.class);

    @Test
    void categoryContextIsStructured() {
        CategoryView view = new CategoryView(null, null, null, null, authorizationService);

        AiPageContext context = view.aiPageContext();

        assertThat(context.page()).isEqualTo("categories");
        assertThat(context.title()).isEqualTo(Messages.get("page.category.title"));
        assertThat(context.filters())
                .containsEntry("brand", Messages.get("ai.context.none"));
        assertThat(context.visibleMetrics()).containsEntry("categories", 0);
        assertThat(context.selectedEntity()).isNull();
    }

    @Test
    void customerContextUsesCountsAndCurrentPage() {
        CustomerView view = new CustomerView(null, null, null);

        AiPageContext context = view.aiPageContext();

        assertThat(context.page()).isEqualTo("customers");
        assertThat(context.title()).isEqualTo(Messages.get("page.customer.title"));
        assertThat(context.visibleMetrics())
                .containsEntry("totalCustomers", 0L)
                .containsEntry("currentPage", 1);
        assertThat(context.filters()).doesNotContainKey("search");
    }

    @Test
    void productContextIncludesPagingAndEmptyFilters() {
        ProductListView view = new ProductListView(null, null, authorizationService);

        AiPageContext context = view.aiPageContext();

        assertThat(context.page()).isEqualTo("products");
        assertThat(context.title()).isEqualTo(Messages.get("page.product.title"));
        assertThat(context.visibleMetrics())
                .containsEntry("productsOnPage", 0)
                .containsEntry("currentPage", 1)
                .containsEntry("totalPages", 0);
        assertThat(context.filters()).containsKeys("brand", "category", "tier");
    }

    @Test
    void promotionContextIncludesFiltersAndPaging() {
        PromotionListView view = new PromotionListView(
                null, null, null, null, null, authorizationService);

        AiPageContext context = view.aiPageContext();

        assertThat(context.page()).isEqualTo("promotions");
        assertThat(context.title()).isEqualTo(Messages.get("page.promotion.title"));
        assertThat(context.filters()).containsEntry("status", Messages.get("ai.context.all"));
        assertThat(context.visibleMetrics())
                .containsEntry("promotionsOnPage", 0)
                .containsEntry("currentPage", 1);
    }

    @Test
    void reportContextExplainsScopeBeforeDataLoads() {
        SettlementReportView settlement = new SettlementReportView(null);
        OrderVolumeReportView orderVolume = new OrderVolumeReportView(null);

        AiPageContext context = settlement.aiPageContext();
        assertThat(context.page()).isEqualTo("reports");
        assertThat(context.filters())
                .containsEntry("storeScope", Messages.get("ai.context.currentStore"));
        assertThat(context.period()).isNull();
        assertThat(orderVolume.aiPageContext().title()).isEqualTo(Messages.get("nav.report.orderVolume"));
    }

    @Test
    void reportContextCarriesMetricsAndInsightsAfterLoad() {
        SettlementReportView settlement = new SettlementReportView(null);
        SettlementReportDto report = new SettlementReportDto();
        report.setTotalOrders(10);
        report.setTotalSales(new BigDecimal("4850000"));
        report.setTotalRefunds(new BigDecimal("97000"));
        report.setTotalDiscounts(new BigDecimal("485000"));
        ReflectionTestUtils.setField(settlement, "latestReport", report);

        AiPageContext context = settlement.aiPageContext();

        assertThat(context.visibleMetrics()).containsEntry("totalOrders", 10);
        assertThat((String) context.visibleMetrics().get("totalSales")).contains("4.850.000");
        assertThat(context.deterministicInsights())
                .containsEntry("refundRateOfSales", "2%")
                .containsEntry("discountRateOfSales", "10%");
    }

    @Test
    void orderVolumeReportCarriesPeakShare() {
        OrderVolumeReportView view = new OrderVolumeReportView(null);
        OrderVolumeReportDto report = new OrderVolumeReportDto();
        report.setPeakTimeOrders(60);
        report.setNonPeakTimeOrders(40);
        ReflectionTestUtils.setField(view, "latestReport", report);

        AiPageContext context = view.aiPageContext();

        assertThat(context.visibleMetrics()).containsEntry("peakTimeOrders", 60);
        assertThat(context.deterministicInsights()).containsEntry("peakHourOrderShare", "60%");
    }
}
