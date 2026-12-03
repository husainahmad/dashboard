package com.harmoni.menu.dashboard.layout.report;

import com.harmoni.menu.dashboard.dto.report.ProductSalesReportDto;
import com.harmoni.menu.dashboard.layout.util.GridSkeleton;
import com.harmoni.menu.dashboard.layout.util.InsightValues;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientReportService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Per-product sales for a date range, grouped by category in the table so a
 * category's contribution can be read without a separate rollup.
 *
 * <p>Unlike the daily report this one is already flat: the service returns one
 * row per product with its category attached.</p>
 */
public class SalesReportView extends AbstractReportView {


    private static final int SKELETON_ROWS = 10;

    private final transient AsyncRestClientReportService reportService;

    private final Grid<ProductSalesReportDto> grid = new Grid<>(ProductSalesReportDto.class, false);

    private final GridSkeleton skeleton = new GridSkeleton(SKELETON_ROWS);

    private List<ProductSalesReportDto> latestRows = List.of();

    /**
     * Creates the sales by product report view.
     *
     * @param reportService report client for the order service
     */
    public SalesReportView(AsyncRestClientReportService reportService) {
        super();
        this.reportService = reportService;
    }

    @Override
    protected String getTitle() {
        return Messages.get("nav.report.sales");
    }

    @Override
    protected String getDescription() {
        return Messages.get("report.sales.description");
    }

    @Override
    protected Component createContent() {
        grid.setSizeFull();
        grid.setEmptyStateText(Messages.get("report.sales.empty"));
        grid.addColumn(row -> row.getCategoryName() == null ? "-" : row.getCategoryName())
                .setHeader(Messages.get(Messages.Keys.LABEL_CATEGORY))
                .setAutoWidth(true)
                .setFlexGrow(1);
        grid.addColumn(row -> row.getProductName() == null ? "-" : row.getProductName())
                .setHeader(Messages.get(Messages.Keys.GRID_HEADER_NAME))
                .setAutoWidth(true)
                .setFlexGrow(1);
        grid.addColumn(row -> row.getQuantity() == null ? 0 : row.getQuantity())
                .setHeader(Messages.get("report.column.quantity"))
                .setAutoWidth(true);
        grid.addColumn(row -> TopProductReportView.money(row.getGrossSales()))
                .setHeader(Messages.get("report.column.gross"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(row -> TopProductReportView.money(row.getDiscount()))
                .setHeader(Messages.get("report.column.discount"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(row -> TopProductReportView.money(row.getNetSales()))
                .setHeader(Messages.get("report.column.netSales"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        return gridSlot(grid, skeleton);
    }

    @Override
    protected void showLoading() {
        skeleton.show();
    }

    @Override
    protected void hideLoading() {
        skeleton.hide();
    }

    @Override
    protected void loadReport(DateRange range) {
        reportService.getSalesAsync(result -> UiUtil.safeAccess(ui, () -> {
            onReportLoaded();
            latestRows = result == null ? List.of() : result;
            grid.setItems(latestRows);
        }), error -> UiUtil.safeAccess(ui, () -> onReportFailed(error)),
                range.startDateTime(), range.endDateTime(), storeIds, null);
    }

    @Override
    protected Map<String, Object> reportMetrics() {
        if (latestRows.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalUnits", totalUnits());
        metrics.put("totalGrossSales", InsightValues.money(sum(ProductSalesReportDto::getGrossSales)));
        metrics.put("totalDiscounts", InsightValues.money(sum(ProductSalesReportDto::getDiscount)));
        metrics.put("totalNetSales", InsightValues.money(sum(ProductSalesReportDto::getNetSales)));
        return metrics;
    }

    @Override
    protected Map<String, Object> reportInsights() {
        if (latestRows.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> insights = new LinkedHashMap<>();
        ProductSalesReportDto top = latestRows.stream()
                .max(Comparator.comparing((ProductSalesReportDto row) -> safe(row.getNetSales())))
                .orElse(null);
        if (top != null) {
            insights.put("topProductByNetSales", top.getProductName() + " ("
                    + InsightValues.money(top.getNetSales()) + ")");
            String share = InsightValues.percent(safe(top.getNetSales()),
                    sum(ProductSalesReportDto::getNetSales));
            if (share != null) {
                insights.put("topProductShareOfNetSales", share);
            }
        }
        categoryNetSales().entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .ifPresent(category -> insights.put("topCategoryByNetSales", category.getKey()
                        + " (" + InsightValues.money(category.getValue()) + ")"));
        return insights;
    }

    private int totalUnits() {
        return latestRows.stream().mapToInt(row -> row.getQuantity() == null ? 0 : row.getQuantity()).sum();
    }

    private BigDecimal sum(Function<ProductSalesReportDto, BigDecimal> getter) {
        return latestRows.stream()
                .map(getter)
                .map(SalesReportView::safe)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<String, BigDecimal> categoryNetSales() {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (ProductSalesReportDto row : latestRows) {
            String category = row.getCategoryName() == null ? "-" : row.getCategoryName();
            totals.merge(category, safe(row.getNetSales()), BigDecimal::add);
        }
        return totals;
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

}
