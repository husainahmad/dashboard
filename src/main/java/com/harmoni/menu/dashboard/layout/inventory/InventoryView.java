package com.harmoni.menu.dashboard.layout.inventory;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.ChainDto;
import com.harmoni.menu.dashboard.dto.InventoryAdjustRequest;
import com.harmoni.menu.dashboard.dto.InventoryItemDto;
import com.harmoni.menu.dashboard.dto.InventoryListDto;
import com.harmoni.menu.dashboard.dto.InventoryPolicyRequest;
import com.harmoni.menu.dashboard.dto.InventoryTrackingRequest;
import com.harmoni.menu.dashboard.dto.StockMovementDto;
import com.harmoni.menu.dashboard.dto.StoreDto;
import com.harmoni.menu.dashboard.layout.component.PageHeader;
import com.harmoni.menu.dashboard.layout.component.StoreCascade;
import com.harmoni.menu.dashboard.layout.util.ActionPermissions;
import com.harmoni.menu.dashboard.layout.util.Css;
import com.harmoni.menu.dashboard.layout.util.GridSkeleton;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientInventoryService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientOrganizationService;
import com.harmoni.menu.dashboard.service.data.rest.RestClientInventoryService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Inventory screen: store selector, stock rows, adjustments, tracking and the
 * movement ledger.
 */
public class InventoryView extends VerticalLayout {

    private static final String TYPE_SKU = "SKU";
    private static final String TYPE_OPTION = "CUSTOMIZATION_OPTION";

    private final AsyncRestClientInventoryService asyncClient;
    private final RestClientInventoryService writeClient;
    private final AsyncRestClientOrganizationService organizationClient;
    private final AccessService accessService;
    private final boolean canWrite;

    private final ComboBox<BrandDto> brand = new ComboBox<>();
    private final ComboBox<ChainDto> chain = new ComboBox<>();
    private final ComboBox<StoreDto> store = new ComboBox<>();
    private final TextField search = new TextField();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final ComboBox<String> policy = new ComboBox<>();
    private final Span trackedCount = new Span();
    private final Span lowCount = new Span();
    private final Span outCount = new Span();
    private final Grid<InventoryItemDto> grid = new Grid<>(InventoryItemDto.class, false);
    private final GridSkeleton skeleton = new GridSkeleton(8);
    private final List<InventoryItemDto> allItems = new ArrayList<>();
    private final Button loadMore = new Button(Messages.get("inventory.loadMore"));

    private StoreCascade cascade;
    private String nextCursor;
    private boolean hasMore;
    private boolean policyUpdating;
    private boolean loadedOnce;

    public InventoryView(AsyncRestClientInventoryService asyncClient,
                         RestClientInventoryService writeClient,
                         AsyncRestClientOrganizationService organizationClient,
                         AccessService accessService,
                         AuthorizationService authorizationService) {
        this.asyncClient = asyncClient;
        this.writeClient = writeClient;
        this.organizationClient = organizationClient;
        this.accessService = accessService;
        this.canWrite = ActionPermissions.canEditInventory(authorizationService);

        setSizeFull();
        setPadding(false);
        setSpacing(true);

        configureFilters();
        configureGrid();
        configureCascade();

        HorizontalLayout toolbar = new HorizontalLayout(brand, chain, store, search,
                typeFilter, statusFilter, policy);
        toolbar.addClassName(Css.TOOLBAR);
        toolbar.addClassName("inventory-toolbar");
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.BASELINE);
        toolbar.setFlexGrow(1, search);

        HorizontalLayout summary = new HorizontalLayout(trackedCount, lowCount, outCount);
        summary.addClassName("inventory-summary");
        summary.setWidthFull();
        trackedCount.addClassName("inventory-summary-item");
        lowCount.addClassName("inventory-summary-item");
        outCount.addClassName("inventory-summary-item");

        VerticalLayout gridWrapper = new VerticalLayout(grid, skeleton);
        gridWrapper.addClassName("grid-slot");
        gridWrapper.setPadding(false);
        gridWrapper.setSpacing(false);
        gridWrapper.setSizeFull();
        gridWrapper.setFlexGrow(1, grid);

        loadMore.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        loadMore.addClassName("inventory-load-more");
        loadMore.setVisible(false);
        loadMore.addClickListener(event -> loadInventory(false));

        add(PageHeader.of("page.inventory.title", "page.inventory.description"),
                toolbar, summary, gridWrapper, loadMore);
        setFlexGrow(1, gridWrapper);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (loadedOnce) {
            return;
        }
        loadedOnce = true;
        cascade.load();
    }

    private void configureCascade() {
        cascade = new StoreCascade(organizationClient, () -> getUI().orElse(null),
                brand, chain, store,
                new StoreCascade.Defaults(accessService.getBrandId(),
                        accessService.getChainId(), accessService.getStoreId()),
                true);
        store.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                loadInventory(true);
            }
        });
    }

    private void configureFilters() {
        search.setLabel(Messages.get(Messages.Keys.LABEL_SEARCH));
        search.setPlaceholder(Messages.get("inventory.search.placeholder"));
        search.setClearButtonVisible(true);
        search.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.LAZY);
        search.addValueChangeListener(event -> loadInventory(true));

        typeFilter.setLabel(Messages.get("inventory.filter.type"));
        typeFilter.setItems("", TYPE_SKU, TYPE_OPTION);
        typeFilter.setItemLabelGenerator(this::typeLabel);
        typeFilter.setClearButtonVisible(true);
        typeFilter.addValueChangeListener(event -> loadInventory(true));

        statusFilter.setLabel(Messages.get("inventory.filter.status"));
        statusFilter.setItems("", "OK", "LOW_STOCK", "OUT_OF_STOCK", "BACKORDER", "UNTRACKED");
        statusFilter.setItemLabelGenerator(this::statusLabel);
        statusFilter.setClearButtonVisible(true);
        statusFilter.addValueChangeListener(event -> loadInventory(true));

        policy.setLabel(Messages.get("inventory.filter.policy"));
        policy.setItems("BLOCK", "ALLOW");
        policy.setItemLabelGenerator(value -> Messages.get(
                "BLOCK".equals(value) ? "inventory.policy.block" : "inventory.policy.allow"));
        policy.setEnabled(false);
        policy.addValueChangeListener(event -> {
            if (!event.isFromClient() || policyUpdating || store.getValue() == null) {
                return;
            }
            savePolicy(event.getValue());
        });

        brand.setWidth("200px");
        chain.setWidth("180px");
        store.setWidth("200px");
        typeFilter.setWidth("170px");
        statusFilter.setWidth("180px");
        policy.setWidth("180px");
    }

    private void configureGrid() {
        grid.setSizeFull();
        grid.setEmptyStateText(Messages.get("inventory.empty"));

        grid.addComponentColumn(this::typeBadge)
                .setHeader(Messages.get("inventory.column.type"))
                .setAutoWidth(true);
        grid.addColumn(InventoryItemDto::getItemName)
                .setHeader(Messages.get("inventory.column.item"))
                .setFlexGrow(1);
        grid.addColumn(item -> item.getGroupName() == null ? "-" : item.getGroupName())
                .setHeader(Messages.get("inventory.column.group"))
                .setAutoWidth(true);
        grid.addColumn(item -> format(item.getQuantity()))
                .setHeader(Messages.get("inventory.column.onHand"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(item -> format(item.getReservedQuantity()))
                .setHeader(Messages.get("inventory.column.reserved"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(item -> format(item.getAvailableQuantity()))
                .setHeader(Messages.get("inventory.column.available"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(item -> format(item.getReorderLevel()))
                .setHeader(Messages.get("inventory.column.reorder"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        grid.addComponentColumn(this::statusBadge)
                .setHeader(Messages.get("inventory.column.status"))
                .setAutoWidth(true);
        grid.addComponentColumn(this::actions)
                .setHeader(Messages.get("inventory.column.actions"))
                .setAutoWidth(true);

        grid.setPartNameGenerator(item -> "inventory-row-"
                + (item.getStatus() == null ? "unknown" : item.getStatus().toLowerCase(Locale.ROOT)));
    }

    private void loadInventory(boolean reset) {
        StoreDto selected = store.getValue();
        if (selected == null || selected.getId() == null) {
            return;
        }
        if (reset) {
            allItems.clear();
            nextCursor = null;
            hasMore = false;
            loadMore.setVisible(false);
        }
        skeleton.show();

        String afterType = null;
        Integer afterId = null;
        if (!reset && nextCursor != null) {
            int separator = nextCursor.indexOf(':');
            if (separator > 0) {
                afterType = nextCursor.substring(0, separator);
                afterId = Integer.valueOf(nextCursor.substring(separator + 1));
            }
        }

        asyncClient.getInventoryAsync(
                result -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    skeleton.hide();
                    if (result != null && result.getItems() != null) {
                        allItems.addAll(result.getItems());
                    }
                    nextCursor = result == null ? null : result.getNextCursor();
                    hasMore = result != null && result.isHasMore();
                    policyUpdating = true;
                    policy.setEnabled(canWrite);
                    policy.setValue(result == null ? "BLOCK" : result.getOversellPolicy());
                    policyUpdating = false;
                    grid.setItems(new ArrayList<>(allItems));
                    loadMore.setVisible(hasMore);
                    updateSummary();
                }),
                error -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    skeleton.hide();
                    UiUtil.errorWithRetry(Messages.get("inventory.loadFailed"),
                            () -> loadInventory(reset));
                }),
                selected.getId(), typeFilter.getValue(), search.getValue(),
                statusFilter.getValue(), afterType, afterId, 50);
    }

    private void updateSummary() {
        long tracked = allItems.stream().filter(InventoryItemDto::isTracked).count();
        long low = allItems.stream()
                .filter(item -> "LOW_STOCK".equals(item.getStatus())
                        || "OUT_OF_STOCK".equals(item.getStatus())
                        || "BACKORDER".equals(item.getStatus()))
                .count();
        long out = allItems.stream().filter(InventoryItemDto::isOutOfStock).count();
        trackedCount.setText(Messages.get("inventory.summary.tracked", tracked));
        lowCount.setText(Messages.get("inventory.summary.low", low));
        outCount.setText(Messages.get("inventory.summary.out", out));
    }

    private Span typeBadge(InventoryItemDto item) {
        Span badge = new Span(typeLabel(item.getItemType()));
        badge.addClassName("inventory-type");
        badge.addClassName(TYPE_OPTION.equals(item.getItemType())
                ? "inventory-type-option" : "inventory-type-sku");
        return badge;
    }

    private Span statusBadge(InventoryItemDto item) {
        Span badge = new Span(statusLabel(item.getStatus()));
        badge.addClassName("inventory-status");
        badge.addClassName("inventory-status-"
                + (item.getStatus() == null ? "unknown" : item.getStatus().toLowerCase(Locale.ROOT)));
        return badge;
    }

    private HorizontalLayout actions(InventoryItemDto item) {
        HorizontalLayout actions = new HorizontalLayout();
        actions.addClassName("inventory-actions");
        actions.setSpacing(true);
        if (canWrite) {
            if (item.isTracked()) {
                Button adjust = new Button(Messages.get("inventory.action.adjust"));
                adjust.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
                adjust.addClickListener(event -> openAdjustDialog(item));
                actions.add(adjust);
            }

            Button tracking = new Button(Messages.get(item.isTracked()
                    ? "inventory.action.editTracking" : "inventory.action.track"));
            tracking.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
            tracking.addClickListener(event -> openTrackingDialog(item));
            actions.add(tracking);
        }
        Button history = new Button(Messages.get("inventory.action.history"));
        history.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
        history.addClickListener(event -> openHistoryDialog(item));
        actions.add(history);
        return actions;
    }

    private void openAdjustDialog(InventoryItemDto item) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Messages.get("inventory.adjust.title", item.getItemName()));
        dialog.setWidth("460px");

        ComboBox<String> mode = new ComboBox<>(Messages.get("inventory.adjust.mode"));
        mode.setItems("RECEIVE", "WASTE", "CORRECTION", "SET");
        mode.setItemLabelGenerator(this::adjustModeLabel);
        mode.setValue("RECEIVE");
        mode.setWidthFull();

        BigDecimalField quantity = new BigDecimalField(Messages.get("inventory.adjust.quantity"));
        quantity.setWidthFull();
        quantity.setValue(BigDecimal.ZERO);

        TextField reason = new TextField(Messages.get("inventory.adjust.reason"));
        reason.setWidthFull();

        TextArea note = new TextArea(Messages.get("inventory.adjust.note"));
        note.setWidthFull();

        FormLayout form = new FormLayout(mode, quantity, reason, note);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        dialog.add(form);

        Button cancel = new Button(Messages.get(Messages.Keys.ACTION_CANCEL), event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button save = new Button(Messages.get(Messages.Keys.ACTION_SAVE));
        save.addClickListener(event -> {
            if (quantity.getValue() == null) {
                quantity.setInvalid(true);
                quantity.setErrorMessage(Messages.get("inventory.validation.quantity"));
                return;
            }
            InventoryAdjustRequest request = new InventoryAdjustRequest();
            request.setStoreId(store.getValue().getId());
            request.setItemType(item.getItemType());
            request.setItemId(item.getItemId());
            request.setMode(mode.getValue());
            request.setQuantity(quantity.getValue());
            request.setReason(reason.getValue());
            request.setNote(note.getValue());
            save.setEnabled(false);
            writeClient.adjust(request).subscribe(
                    response -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                        UiUtil.success(Messages.get("inventory.adjusted"));
                        dialog.close();
                        loadInventory(true);
                    }),
                    error -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                        save.setEnabled(true);
                        UiUtil.error(Messages.get("inventory.adjustFailed"));
                    }));
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void openTrackingDialog(InventoryItemDto item) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Messages.get("inventory.tracking.title", item.getItemName()));
        dialog.setWidth("460px");

        Checkbox tracked = new Checkbox(Messages.get("inventory.tracking.enabled"), item.isTracked());
        BigDecimalField quantity = new BigDecimalField(Messages.get("inventory.tracking.quantity"));
        quantity.setValue(item.getQuantity() == null ? BigDecimal.ZERO : item.getQuantity());
        BigDecimalField reorder = new BigDecimalField(Messages.get("inventory.tracking.reorder"));
        reorder.setValue(item.getReorderLevel() == null ? BigDecimal.ZERO : item.getReorderLevel());
        ComboBox<String> backorder = new ComboBox<>(Messages.get("inventory.tracking.backorder"));
        backorder.setItems("INHERIT", "ALLOW", "BLOCK");
        backorder.setItemLabelGenerator(value -> Messages.get(
                "INHERIT".equals(value) ? "inventory.backorder.inherit"
                        : "ALLOW".equals(value) ? "inventory.backorder.allow"
                        : "inventory.backorder.block"));
        backorder.setValue(item.getAllowBackorderOverride() == null ? "INHERIT"
                : item.getAllowBackorderOverride() ? "ALLOW" : "BLOCK");
        backorder.setWidthFull();

        FormLayout form = new FormLayout(tracked, quantity, reorder, backorder);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1));
        dialog.add(form);

        Button cancel = new Button(Messages.get(Messages.Keys.ACTION_CANCEL), event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button save = new Button(Messages.get(Messages.Keys.ACTION_SAVE));
        save.addClickListener(event -> {
            InventoryTrackingRequest request = new InventoryTrackingRequest();
            request.setStoreId(store.getValue().getId());
            request.setItemType(item.getItemType());
            request.setItemId(item.getItemId());
            request.setTracked(tracked.getValue());
            request.setQuantity(quantity.getValue());
            request.setReorderLevel(reorder.getValue());
            if (!"INHERIT".equals(backorder.getValue())) {
                request.setAllowBackorder("ALLOW".equals(backorder.getValue()));
            }
            save.setEnabled(false);
            writeClient.updateTracking(request).subscribe(
                    response -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                        UiUtil.success(Messages.get("inventory.tracking.saved"));
                        dialog.close();
                        loadInventory(true);
                    }),
                    error -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                        save.setEnabled(true);
                        UiUtil.error(Messages.get("inventory.tracking.failed"));
                    }));
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void openHistoryDialog(InventoryItemDto item) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(Messages.get("inventory.history.title", item.getItemName()));
        dialog.setWidth("820px");

        Grid<StockMovementDto> movements = new Grid<>(StockMovementDto.class, false);
        movements.setSizeFull();
        movements.setEmptyStateText(Messages.get("inventory.history.empty"));
        movements.addColumn(row -> row.getMovementType() == null ? "-" : row.getMovementType())
                .setHeader(Messages.get("inventory.history.type"))
                .setAutoWidth(true);
        movements.addColumn(row -> format(row.getQuantityDelta()))
                .setHeader(Messages.get("inventory.history.delta"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        movements.addColumn(row -> format(row.getQuantityAfter()))
                .setHeader(Messages.get("inventory.history.after"))
                .setAutoWidth(true)
                .setTextAlign(ColumnTextAlign.END);
        movements.addColumn(row -> row.getReferenceId() == null ? "-" : row.getReferenceId())
                .setHeader(Messages.get("inventory.history.reference"))
                .setAutoWidth(true);
        movements.addColumn(row -> row.getReason() == null ? "-" : row.getReason())
                .setHeader(Messages.get("inventory.history.reason"))
                .setAutoWidth(true);
        movements.addColumn(row -> row.getCreatedBy() == null ? "-" : row.getCreatedBy())
                .setHeader(Messages.get("inventory.history.by"))
                .setAutoWidth(true);
        movements.addColumn(row -> formatDate(row.getCreatedAt()))
                .setHeader(Messages.get("inventory.history.when"))
                .setAutoWidth(true);
        movements.setHeight("420px");

        dialog.add(movements);
        Button close = new Button(Messages.get(Messages.Keys.ACTION_CLOSE), event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        dialog.getFooter().add(close);
        dialog.open();

        asyncClient.getMovementsAsync(
                rows -> UiUtil.safeAccess(getUI().orElse(null),
                        () -> movements.setItems(rows == null ? List.of() : rows)),
                error -> UiUtil.safeAccess(getUI().orElse(null),
                        () -> UiUtil.error(Messages.get("inventory.history.failed"))),
                store.getValue().getId(), item.getItemType(), item.getItemId(), 200);
    }

    private void savePolicy(String value) {
        if (store.getValue() == null || value == null) {
            return;
        }
        policy.setEnabled(false);
        InventoryPolicyRequest request = new InventoryPolicyRequest();
        request.setStoreId(store.getValue().getId());
        request.setPolicy(value);
        writeClient.updatePolicy(request).subscribe(
                response -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    UiUtil.success(Messages.get("inventory.policy.saved"));
                    loadInventory(true);
                }),
                error -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    policy.setEnabled(canWrite);
                    UiUtil.error(Messages.get("inventory.policy.failed"));
                }));
    }

    private String typeLabel(String value) {
        if (value == null || value.isBlank()) {
            return Messages.get("inventory.type.all");
        }
        return Messages.get(TYPE_OPTION.equals(value) ? "inventory.type.option" : "inventory.type.sku");
    }

    private String statusLabel(String value) {
        if (value == null || value.isBlank()) {
            return Messages.get("inventory.status.all");
        }
        return Messages.get("inventory.status." + value.toLowerCase(Locale.ROOT));
    }

    private String adjustModeLabel(String value) {
        return Messages.get("inventory.adjust.mode." + value.toLowerCase(Locale.ROOT));
    }

    private static String format(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }

    private static String formatDate(Date date) {
        return date == null ? "-" : new SimpleDateFormat("dd MMM yyyy HH:mm").format(date);
    }

    private static boolean contains(String value, String term) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(term);
    }
}
