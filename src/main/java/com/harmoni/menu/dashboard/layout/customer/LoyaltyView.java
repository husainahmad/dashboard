package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.LoyaltyCampaignDto;
import com.harmoni.menu.dashboard.layout.AbstractListView;
import com.harmoni.menu.dashboard.layout.ai.AiContextProvider;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.layout.component.PageHeader;
import com.harmoni.menu.dashboard.layout.util.ActionPermissions;
import com.harmoni.menu.dashboard.layout.util.Css;
import com.harmoni.menu.dashboard.layout.util.GridSkeleton;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientCustomerService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientCustomerService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Loyalty campaign browser: a brand/search/status toolbar over a paged grid,
 * with campaign creation in a dialog. The page used to keep the create form
 * inline beside the results; splitting them makes the reward configuration
 * easier to scan and leaves the grid the full width it needs.
 */
public class LoyaltyView extends AbstractListView implements AiContextProvider {

    private static final int PAGE_SIZE = 10;

    private final AsyncRestClientCustomerService asyncClient;
    private final RestClientCustomerService writeClient;
    private final AsyncRestClientOrganizationService organizationClient;
    private final AccessService accessService;
    private final boolean canWrite;

    private final Grid<LoyaltyCampaignDto> grid = new Grid<>(LoyaltyCampaignDto.class, false);
    private final GridSkeleton skeleton = new GridSkeleton(PAGE_SIZE);
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final Span count = new Span();
    private final Button addButton;
    private final HorizontalLayout toolbar;
    private final AtomicInteger requestGeneration = new AtomicInteger();

    private final List<LoyaltyCampaignDto> allCampaigns = new ArrayList<>();
    private List<LoyaltyCampaignDto> filteredCampaigns = List.of();
    private boolean brandsLoaded;

    public LoyaltyView(AsyncRestClientCustomerService asyncClient,
                       RestClientCustomerService writeClient,
                       AsyncRestClientOrganizationService organizationClient,
                       AccessService accessService,
                       AuthorizationService authorizationService) {
        this.asyncClient = asyncClient;
        this.writeClient = writeClient;
        this.organizationClient = organizationClient;
        this.accessService = accessService;
        this.canWrite = ActionPermissions.canEditCustomer(authorizationService);

        setSizeFull();
        setPadding(false);
        setSpacing(true);

        configureBrandFilter(() -> {
            currentPage = 1;
            fetchCampaigns();
        });
        brandFilter.setWidth("220px");
        brandFilter.setClearButtonVisible(false);

        configureSearch();
        configureStatusFilter();
        configureGrid();

        addButton = UiUtil.addButton(Messages.get("loyalty.new"), event -> openDialog());
        addButton.setVisible(canWrite);
        addButton.setEnabled(false);

        toolbar = toolbar();
        PageHeader header = PageHeader.of("page.loyalty.title", "page.loyalty.description", addButton);
        HorizontalLayout content = gridSlot(grid, skeleton);

        add(header, toolbar, content, paginationFooter(this::previousPage, this::nextPage));
        setFlexGrow(1, content);
    }

    @Override
    public AiPageContext aiPageContext() {
        Map<String, Object> filters = new LinkedHashMap<>();
        BrandDto brand = brandFilter.getValue();
        filters.put("brand", brand == null || brand.getName() == null || brand.getName().isBlank()
                ? Messages.get("ai.context.none") : brand.getName());
        filters.put("status", statusFilter.getValue() == null
                ? Messages.get("ai.context.all")
                : LoyaltyCampaignRules.statusLabel(statusFilter.getValue()));
        if (filterText.getValue() != null && !filterText.getValue().isBlank()) {
            filters.put("search", filterText.getValue());
        }

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("campaigns", filteredCampaigns.size());
        metrics.put("activeCampaigns", filteredCampaigns.stream()
                .filter(campaign -> "ACTIVE".equalsIgnoreCase(campaign.getStatus()))
                .count());

        return new AiPageContext("loyalty", Messages.get("page.loyalty.title"), null,
                filters, metrics, null,
                List.of(Messages.get("dashboard.ai.suggest.customers")));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (brandsLoaded) {
            return;
        }
        brandsLoaded = true;
        loadBrands(organizationClient, accessService, this::fetchCampaigns);
    }

    @Override
    public Component getToolbarComponent() {
        return toolbar;
    }

    private HorizontalLayout toolbar() {
        HorizontalLayout row = new HorizontalLayout(brandFilter, filterText, statusFilter, count);
        row.addClassName(Css.TOOLBAR);
        row.addClassName("loyalty-toolbar");
        row.setWidthFull();
        row.setAlignItems(Alignment.BASELINE);
        row.setFlexGrow(1, filterText);

        count.addClassName("loyalty-count");
        return row;
    }

    private void configureSearch() {
        configureSearchFilter();
        filterText.setPlaceholder(Messages.get("loyalty.search.placeholder"));
        filterText.addValueChangeListener(event -> {
            if (!event.isFromClient()) {
                return;
            }
            currentPage = 1;
            applyFilters();
        });
    }

    private void configureStatusFilter() {
        statusFilter.setLabel(Messages.get("loyalty.filter.status"));
        statusFilter.setPlaceholder(Messages.get("loyalty.filter.allStatuses"));
        statusFilter.setItemLabelGenerator(LoyaltyCampaignRules::statusLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.setWidth("180px");
        statusFilter.addValueChangeListener(event -> {
            if (!event.isFromClient()) {
                return;
            }
            currentPage = 1;
            applyFilters();
        });
    }

    private void configureGrid() {
        grid.setSizeFull();
        grid.setEmptyStateText(Messages.get("loyalty.empty"));

        grid.addComponentColumn(this::codeCell)
                .setHeader(Messages.get("loyalty.column.code"))
                .setAutoWidth(true)
                .setFlexGrow(0);
        grid.addColumn(campaign -> campaign.getName() == null ? "-" : campaign.getName())
                .setHeader(Messages.get("loyalty.column.name"))
                .setFlexGrow(1);
        grid.addComponentColumn(this::rewardBadge)
                .setHeader(Messages.get("loyalty.column.reward"))
                .setAutoWidth(true);
        grid.addColumn(campaign -> LoyaltyCampaignRules.thresholdLabel(campaign.getThreshold()))
                .setHeader(Messages.get("loyalty.column.threshold"))
                .setAutoWidth(true);
        grid.addColumn(LoyaltyCampaignRules::scheduleLabel)
                .setHeader(Messages.get("loyalty.column.schedule"))
                .setAutoWidth(true);
        grid.addComponentColumn(this::statusBadge)
                .setHeader(Messages.get("loyalty.column.status"))
                .setAutoWidth(true);
        if (canWrite) {
            grid.addComponentColumn(this::actionCell)
                    .setHeader(Messages.get("loyalty.column.actions"))
                    .setAutoWidth(true);
        }

        grid.setPartNameGenerator(campaign ->
                "loyalty-row-" + LoyaltyCampaignRules.statusKey(campaign.getStatus()));
    }

    private Component codeCell(LoyaltyCampaignDto campaign) {
        Span code = new Span(campaign.getCode() == null || campaign.getCode().isBlank()
                ? "-" : campaign.getCode());
        code.addClassName("loyalty-code");
        return code;
    }

    private Component rewardBadge(LoyaltyCampaignDto campaign) {
        Span badge = new Span(LoyaltyCampaignRules.rewardLabel(campaign));
        badge.addClassName("loyalty-reward");
        return badge;
    }

    private Component statusBadge(LoyaltyCampaignDto campaign) {
        Span badge = new Span(LoyaltyCampaignRules.statusLabel(campaign.getStatus()));
        badge.addClassName("loyalty-status");
        badge.addClassName("loyalty-status-" + LoyaltyCampaignRules.statusKey(campaign.getStatus()));
        return badge;
    }

    private Component actionCell(LoyaltyCampaignDto campaign) {
        boolean active = "ACTIVE".equalsIgnoreCase(campaign.getStatus());
        Button activate = new Button(Messages.get("loyalty.action.activate"));
        activate.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
        activate.setEnabled(campaign.getId() != null && !active);
        activate.addClickListener(event -> confirmActivate(campaign));
        return activate;
    }

    private void openDialog() {
        if (!canWrite) {
            return;
        }
        BrandDto brand = brandFilter.getValue();
        if (brand == null || brand.getId() == null) {
            UiUtil.error(Messages.get("loyalty.validation.brand"));
            return;
        }
        new LoyaltyCampaignDialog(writeClient, brand, this::reloadAfterWrite).open();
    }

    private void confirmActivate(LoyaltyCampaignDto campaign) {
        if (!canWrite || campaign == null || campaign.getId() == null) {
            return;
        }
        String name = campaign.getName() == null || campaign.getName().isBlank()
                ? campaign.getCode() : campaign.getName();
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader(Messages.get("loyalty.activate.title"));
        dialog.setText(Messages.get("loyalty.activate.confirm", name == null ? "" : name));
        dialog.setCancelable(true);
        dialog.setConfirmText(Messages.get("loyalty.action.activate"));
        dialog.addConfirmListener(event -> activate(campaign.getId()));
        dialog.open();
    }

    private void activate(Long id) {
        writeClient.activateLoyaltyCampaign(id).subscribe(
                response -> onUi(() -> {
                    UiUtil.success(Messages.get("loyalty.activated"));
                    fetchCampaigns();
                }),
                error -> onUi(() -> UiUtil.error(Messages.get("loyalty.activateFailed"))));
    }

    private void reloadAfterWrite() {
        currentPage = 1;
        fetchCampaigns();
    }

    private void fetchCampaigns() {
        UI currentUi = currentUi();
        if (currentUi == null) {
            return;
        }
        BrandDto brand = brandFilter.getValue();
        addButton.setEnabled(canWrite && brand != null && brand.getId() != null);

        Integer brandId = selectedBrandId(accessService);
        if (brandId == null) {
            allCampaigns.clear();
            updateStatusOptions();
            applyFilters();
            return;
        }

        int generation = requestGeneration.incrementAndGet();
        skeleton.show();
        asyncClient.getLoyaltyCampaignsAsync(
                rows -> UiUtil.safeAccess(currentUi, () -> {
                    if (generation != requestGeneration.get()) {
                        return;
                    }
                    skeleton.hide();
                    allCampaigns.clear();
                    if (rows != null) {
                        allCampaigns.addAll(Arrays.asList(rows));
                    }
                    updateStatusOptions();
                    applyFilters();
                }),
                error -> UiUtil.safeAccess(currentUi, () -> {
                    if (generation != requestGeneration.get()) {
                        return;
                    }
                    skeleton.hide();
                    UiUtil.errorWithRetry(Messages.get("loyalty.loadFailed"), this::fetchCampaigns);
                }),
                brandId);
    }

    private void updateStatusOptions() {
        String selected = statusFilter.getValue();
        List<String> statuses = allCampaigns.stream()
                .map(LoyaltyCampaignDto::getStatus)
                .filter(status -> status != null && !status.isBlank())
                .distinct()
                .sorted()
                .toList();
        statusFilter.setItems(statuses);
        if (selected != null && statuses.contains(selected)) {
            statusFilter.setValue(selected);
        }
    }

    private void applyFilters() {
        String status = statusFilter.getValue();
        filteredCampaigns = allCampaigns.stream()
                .filter(campaign -> status == null || status.equalsIgnoreCase(campaign.getStatus()))
                .filter(campaign -> LoyaltyCampaignRules.matches(campaign, filterText.getValue()))
                .toList();

        grid.setEmptyStateText(Messages.get(allCampaigns.isEmpty()
                ? "loyalty.empty" : "loyalty.emptyFiltered"));

        totalPages = filteredCampaigns.isEmpty()
                ? 0 : (filteredCampaigns.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        if (totalPages == 0) {
            currentPage = 1;
        } else if (currentPage > totalPages) {
            currentPage = totalPages;
        }

        applyPage();
        count.setText(Messages.get("loyalty.count", filteredCampaigns.size()));
        if (paginationBar != null) {
            paginationBar.setVisible(totalPages > 1);
        }
        updatePagination();
    }

    private void applyPage() {
        if (filteredCampaigns.isEmpty()) {
            grid.setItems(List.of());
            return;
        }
        int from = Math.min(Math.max(0, (currentPage - 1) * PAGE_SIZE), filteredCampaigns.size());
        int to = Math.min(from + PAGE_SIZE, filteredCampaigns.size());
        grid.setItems(new ArrayList<>(filteredCampaigns.subList(from, to)));
    }

    private void previousPage() {
        if (currentPage > 1) {
            currentPage--;
            applyPage();
            updatePagination();
        }
    }

    private void nextPage() {
        if (currentPage < totalPages) {
            currentPage++;
            applyPage();
            updatePagination();
        }
    }

    private UI currentUi() {
        return ui != null ? ui : getUI().orElse(null);
    }

    private void onUi(Runnable action) {
        UiUtil.safeAccess(currentUi(), action);
    }
}