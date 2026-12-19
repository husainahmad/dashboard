package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.CategoryDto;
import com.harmoni.menu.dashboard.dto.ProductDto;
import com.harmoni.menu.dashboard.dto.SkuDto;
import com.harmoni.menu.dashboard.dto.SkuTierPriceDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientMenuService;
import com.harmoni.menu.dashboard.util.Messages;
import com.harmoni.menu.dashboard.util.ObjectUtil;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Component picker for a combo selection group. Categories are loaded from the
 * Category API for the active brand, then selecting a category lists its
 * products from the product API. Only SIMPLE products can be selected.
 */
public class ComboComponentSelectorDialog extends Dialog {

    private static final int PRODUCT_PAGE_SIZE = 1000;

    private final AsyncRestClientMenuService menuService;
    private final Integer brandId;
    private final List<TierDto> tierDtos;
    private final ProductFormDelegate delegate;
    private final Set<Integer> excludedProductIds;
    private final Consumer<ComboProductOption> onSelect;
    private final TextField searchField = new TextField();
    private final ComboBox<CategoryDto> categoryFilter = new ComboBox<>();
    private final VerticalLayout optionList = new VerticalLayout();

    private final List<CategoryDto> allCategories = new ArrayList<>();
    private final List<ComboProductOption> currentOptions = new ArrayList<>();
    private boolean initialLoadStarted;
    private boolean loadingProducts = true;
    private boolean noCategories;
    private int productLoadGeneration;

    public ComboComponentSelectorDialog(AsyncRestClientMenuService menuService,
                                        Integer brandId,
                                        List<TierDto> tierDtos,
                                        ProductFormDelegate delegate,
                                        Set<Integer> excludedProductIds,
                                        Consumer<ComboProductOption> onSelect) {
        this.menuService = menuService;
        this.brandId = brandId;
        this.tierDtos = tierDtos == null ? List.of() : List.copyOf(tierDtos);
        this.delegate = delegate;
        this.excludedProductIds = excludedProductIds == null ? Set.of() : Set.copyOf(excludedProductIds);
        this.onSelect = onSelect;

        setHeaderTitle(Messages.get("dialog.comboComponent.title"));
        addClassName("combo-selector-dialog");
        setWidth("640px");
        setMaxWidth("95vw");
        setHeight("72vh");
        setModal(true);
        setDraggable(true);
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        buildContent();
        renderOptions();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (!initialLoadStarted) {
            initialLoadStarted = true;
            loadCategories();
        }
    }

    private void buildContent() {
        VerticalLayout content = new VerticalLayout();
        content.setPadding(false);
        content.setSpacing(true);
        content.setSizeFull();

        searchField.setLabel(Messages.get(Messages.Keys.LABEL_SEARCH));
        searchField.setPlaceholder(Messages.get("dialog.comboComponent.searchPlaceholder"));
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.setWidthFull();
        searchField.addValueChangeListener(event -> renderOptions());

        categoryFilter.setLabel(Messages.get("dialog.comboComponent.category"));
        categoryFilter.setItemLabelGenerator(CategoryDto::getName);
        categoryFilter.setWidthFull();
        categoryFilter.addValueChangeListener(event -> {
            if (event.getValue() != null) {
                loadProducts(event.getValue());
            }
        });

        HorizontalLayout filters = new HorizontalLayout(searchField, categoryFilter);
        filters.setWidthFull();
        filters.setPadding(false);
        filters.setSpacing(true);
        filters.setAlignItems(FlexComponent.Alignment.END);
        filters.setFlexGrow(1, searchField);

        optionList.addClassName("combo-selector-list");
        optionList.setPadding(false);
        optionList.setSpacing(true);
        optionList.setWidthFull();

        Div scroll = new Div(optionList);
        scroll.addClassName("combo-selector-scroll");
        scroll.setWidthFull();
        scroll.setHeight("100%");

        content.add(filters, scroll);
        content.setFlexGrow(1, scroll);
        // Keep global list shortcuts (e.g. "n" for new product) from firing while
        // typing in the dialog's search or category filters.
        content.getElement().addEventListener("keydown", domEvent -> { }).stopPropagation();
        getElement().addEventListener("keydown", domEvent -> { }).stopPropagation();
        add(content);

        Button cancel = new Button(Messages.get(Messages.Keys.ACTION_CANCEL), event -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        getFooter().add(cancel);
    }

    /**
     * Loads categories for the active brand from the Category API.
     */
    void loadCategories() {
        if (menuService == null || brandId == null || brandId <= 0) {
            loadingProducts = false;
            showError(Messages.get("dialog.comboComponent.brandRequired"));
            renderOptions();
            return;
        }
        loadingProducts = true;
        noCategories = false;
        renderOptions();

        menuService.getAllCategoryAsync(
                categories -> runOnUi(() -> applyCategories(categories)),
                error -> runOnUi(() -> {
                    loadingProducts = false;
                    currentOptions.clear();
                    renderOptions();
                    showError(Messages.get("dialog.comboComponent.categoryLoadFailed"));
                }),
                brandId);
    }

    void applyCategories(List<CategoryDto> categories) {
        allCategories.clear();
        if (categories != null) {
            categories.stream().filter(Objects::nonNull).forEach(allCategories::add);
        }
        categoryFilter.setItems(allCategories);
        if (allCategories.isEmpty()) {
            noCategories = true;
            loadingProducts = false;
            currentOptions.clear();
            categoryFilter.clear();
            renderOptions();
            return;
        }
        noCategories = false;
        CategoryDto first = allCategories.getFirst();
        CategoryDto previous = categoryFilter.getValue();
        categoryFilter.setValue(first);
        if (Objects.equals(previous, first)) {
            loadProducts(first);
        }
    }

    /**
     * Loads products for the chosen category from the product API.
     */
    void loadProducts(CategoryDto category) {
        if (category == null || category.getId() == null || category.getId() <= 0) {
            return;
        }
        if (menuService == null || brandId == null || brandId <= 0) {
            loadingProducts = false;
            showError(Messages.get("dialog.comboComponent.brandRequired"));
            renderOptions();
            return;
        }
        int generation = ++productLoadGeneration;
        loadingProducts = true;
        currentOptions.clear();
        renderOptions();

        menuService.getAllProductCategoryBrandAsync(
                result -> runOnUi(() -> {
                    if (generation != productLoadGeneration) {
                        return;
                    }
                    applyProducts(result, category);
                }),
                error -> runOnUi(() -> {
                    if (generation != productLoadGeneration) {
                        return;
                    }
                    loadingProducts = false;
                    currentOptions.clear();
                    renderOptions();
                    showError(Messages.get("dialog.comboComponent.loadFailed"));
                }),
                category.getId(), brandId, 0, PRODUCT_PAGE_SIZE, "");
    }

    void applyProducts(Map<String, Object> result, CategoryDto category) {
        loadingProducts = false;
        noCategories = false;
        currentOptions.clear();
        List<ProductDto> products = ObjectUtil.extractDataList(result, ProductDto.class);
        for (ProductDto product : products) {
            if (product == null || product.getId() == null) {
                continue;
            }
            if (product.getType() == ProductType.COMBO) {
                continue;
            }
            if (excludedProductIds.contains(product.getId())) {
                continue;
            }
            currentOptions.add(toOption(product, category));
        }
        renderOptions();
        fetchMissingReferenceTierPrices();
    }

    private void fetchMissingReferenceTierPrices() {
        TierDto tier = referenceTier();
        if (menuService == null || tier == null || tier.getId() == null) {
            return;
        }
        Integer tierId = tier.getId();
        List<Integer> missingSkuIds = currentOptions.stream()
                .filter(option -> option.priceForTier(tierId) == null)
                .map(ComboProductOption::skuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (missingSkuIds.isEmpty()) {
            return;
        }
        int generation = productLoadGeneration;
        menuService.getDetailSkuTierPriceAsync(
                tierPrices -> runOnUi(() -> {
                    if (generation != productLoadGeneration) {
                        return;
                    }
                    applyFetchedTierPrices(tierPrices, tierId);
                }),
                missingSkuIds, tierId);
    }

    private void applyFetchedTierPrices(List<SkuTierPriceDto> tierPrices, Integer tierId) {
        if (tierPrices == null || tierPrices.isEmpty()) {
            return;
        }
        for (SkuTierPriceDto tierPrice : tierPrices) {
            if (tierPrice == null || tierPrice.getSkuId() == null || tierPrice.getPrice() == null) {
                continue;
            }
            for (int i = 0; i < currentOptions.size(); i++) {
                ComboProductOption option = currentOptions.get(i);
                if (!Objects.equals(option.skuId(), tierPrice.getSkuId())
                        || option.priceForTier(tierId) != null) {
                    continue;
                }
                Map<Integer, Double> prices = new LinkedHashMap<>(option.tierPrices());
                prices.put(tierId, tierPrice.getPrice());
                currentOptions.set(i, new ComboProductOption(option.productId(), option.skuId(),
                        option.name(), option.sku(), option.categoryName(), prices,
                        option.imageUrl(), option.type()));
            }
        }
        renderOptions();
    }

    private static ComboProductOption toOption(ProductDto product, CategoryDto category) {
        SkuDto sku = primarySku(product);
        String categoryName = product.getCategoryDto() != null
                && product.getCategoryDto().getName() != null
                && !product.getCategoryDto().getName().isBlank()
                ? product.getCategoryDto().getName()
                : (category == null ? "" : category.getName());
        ProductType type = product.getType() == null ? ProductType.SIMPLE : product.getType();
        String imageUrl = product.getProductImageDto() == null
                ? null
                : product.getProductImageDto().getUrl();
        return new ComboProductOption(
                product.getId(),
                sku == null ? null : sku.getId(),
                product.getName(),
                sku == null || sku.getName() == null || sku.getName().isBlank()
                        ? Messages.get(Messages.Keys.PREVIEW_NOT_SET)
                        : sku.getName(),
                categoryName,
                tierPrices(sku),
                imageUrl,
                type);
    }

    private static SkuDto primarySku(ProductDto product) {
        if (product.getSkuDtos() == null || product.getSkuDtos().isEmpty()) {
            return null;
        }
        return product.getSkuDtos().stream()
                .filter(Objects::nonNull)
                .filter(sku -> !Boolean.FALSE.equals(sku.getActive()))
                .findFirst()
                .orElseGet(() -> product.getSkuDtos().stream()
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null));
    }

    private static Map<Integer, Double> tierPrices(SkuDto sku) {
        Map<Integer, Double> prices = new LinkedHashMap<>();
        if (sku == null) {
            return prices;
        }
        if (sku.getSkuTierPriceDtos() != null) {
            prices.putAll(mapTierPrices(sku.getSkuTierPriceDtos(), null));
        }
        if (prices.isEmpty() && sku.getTierPriceDto() != null) {
            prices.putAll(mapTierPrices(List.of(sku.getTierPriceDto()), null));
        }
        return prices;
    }

    private static Map<Integer, Double> mapTierPrices(List<SkuTierPriceDto> tierPriceDtos, Integer fallbackTierId) {
        Map<Integer, Double> prices = new LinkedHashMap<>();
        if (tierPriceDtos == null) {
            return prices;
        }
        for (SkuTierPriceDto tierPrice : tierPriceDtos) {
            if (tierPrice == null || tierPrice.getPrice() == null) {
                continue;
            }
            Integer tierId = tierPrice.getTierId();
            if (tierId == null && tierPrice.getTierDto() != null) {
                tierId = tierPrice.getTierDto().getId();
            }
            if (tierId == null) {
                tierId = fallbackTierId;
            }
            if (tierId != null) {
                prices.putIfAbsent(tierId, tierPrice.getPrice());
            }
        }
        return prices;
    }

    private TierDto referenceTier() {
        return tierDtos.stream()
                .filter(Objects::nonNull)
                .filter(tier -> tier.getId() != null && tier.getId() > 0)
                .findFirst()
                .orElseGet(() -> tierDtos.stream().filter(Objects::nonNull).findFirst().orElse(null));
    }

    private String priceText(ComboProductOption option) {
        TierDto tier = referenceTier();
        Double price = tier == null ? null : option.priceForTier(tier.getId());
        if (price == null) {
            price = option.tierPrices().values().stream()
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
        }
        return price == null ? Messages.get(Messages.Keys.PREVIEW_NOT_SET) : UiUtil.rupiah(price);
    }

    private String priceTierCaption() {
        TierDto tier = referenceTier();
        return tier == null || tier.getName() == null || tier.getName().isBlank()
                ? Messages.get("dialog.comboComponent.price")
                : tier.getName();
    }

    private void renderOptions() {
        optionList.removeAll();
        if (loadingProducts) {
            optionList.add(stateMessage(VaadinIcon.HOURGLASS, Messages.get("dialog.comboComponent.loading")));
            return;
        }
        if (noCategories) {
            optionList.add(stateMessage(VaadinIcon.FOLDER, Messages.get("dialog.comboComponent.noCategories")));
            return;
        }
        List<ComboProductOption> options = visibleOptions();
        if (options.isEmpty()) {
            optionList.add(stateMessage(VaadinIcon.SEARCH, Messages.get("dialog.comboComponent.empty")));
            return;
        }
        options.forEach(option -> optionList.add(optionRow(option)));
    }

    private Div stateMessage(VaadinIcon icon, String text) {
        Div state = new Div();
        state.addClassName("combo-selector-empty");
        Icon stateIcon = icon.create();
        stateIcon.addClassName("combo-selector-empty-icon");
        Span label = new Span(text);
        state.add(stateIcon, label);
        return state;
    }

    List<ComboProductOption> visibleOptions() {
        String query = searchField.getValue() == null
                ? ""
                : searchField.getValue().trim().toLowerCase(Locale.ROOT);
        String categoryName = categoryFilter.getValue() == null ? null : categoryFilter.getValue().getName();
        return currentOptions.stream()
                .filter(option -> option.isSimple())
                .filter(option -> categoryName == null || categoryName.equals(option.categoryName()))
                .filter(option -> query.isEmpty()
                        || contains(option.name(), query)
                        || contains(option.sku(), query))
                .toList();
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private HorizontalLayout optionRow(ComboProductOption option) {
        Span name = new Span(option.name());
        name.addClassName("combo-option-name");
        Span sku = new Span(option.sku());
        sku.addClassName("combo-option-sku");
        VerticalLayout info = new VerticalLayout(name, sku);
        info.setPadding(false);
        info.setSpacing(false);
        info.setFlexGrow(1);
        info.getElement().getStyle().remove("width");
        info.addClassName("combo-option-info");

        Span priceTier = new Span(priceTierCaption());
        priceTier.addClassName("combo-option-price-tier");
        Span price = new Span(priceText(option));
        price.addClassName("combo-option-price");
        VerticalLayout priceBox = new VerticalLayout(priceTier, price);
        priceBox.setPadding(false);
        priceBox.setSpacing(false);
        priceBox.getElement().getStyle().remove("width");
        priceBox.addClassName("combo-option-price-box");

        Button select = new Button(Messages.get("dialog.comboComponent.select"), event -> {
            if (onSelect != null) {
                onSelect.accept(option);
            }
            close();
        });
        select.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        select.addClassName("combo-option-select");

        HorizontalLayout row = new HorizontalLayout(info, priceBox, select);
        row.addClassName("combo-selector-option");
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(true);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    private void runOnUi(Runnable action) {
        UI ui = delegate != null ? delegate.getUi() : getUI().orElse(null);
        if (ui == null) {
            action.run();
            return;
        }
        UiUtil.safeAccess(ui, action);
    }

    private void showError(String message) {
        if (delegate != null) {
            delegate.showError(message);
        } else {
            UiUtil.safeAccess(getUI().orElse(null), () -> UiUtil.error(message));
        }
    }

    TextField searchField() {
        return searchField;
    }

    ComboBox<CategoryDto> categoryFilter() {
        return categoryFilter;
    }

    VerticalLayout optionList() {
        return optionList;
    }

    List<CategoryDto> allCategories() {
        return List.copyOf(allCategories);
    }

    List<ComboProductOption> currentOptions() {
        return List.copyOf(currentOptions);
    }
}
