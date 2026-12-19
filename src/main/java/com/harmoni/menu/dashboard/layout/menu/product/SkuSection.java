package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.SkuDto;
import com.harmoni.menu.dashboard.dto.SkuTierPriceDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns the SKU/tier-price editor of the product form: card rendering, add,
 * delete and the draft-to-payload conversion. Edits are written directly into
 * {@link SkuTreeItem}, which is the single source of truth.
 *
 * <p>Each SKU renders as a compact card with its own name/description fields
 * and a responsive grid of tier price inputs. The grid of tiers wraps instead
 * of forcing horizontal scrolling, and the combo mode locks the editor to the
 * single base SKU the backend requires.</p>
 */
public class SkuSection {

    private static final int MIN_SKUS = 1;

    private final List<TierDto> tierDtos;
    private final ProductFormDelegate delegate;
    private final List<SkuTreeItem> skuItems = new ArrayList<>();
    private final List<SkuCardFields> cardFields = new ArrayList<>();
    private final VerticalLayout root = new VerticalLayout();
    private final HorizontalLayout header = new HorizontalLayout();
    private final VerticalLayout skuList = new VerticalLayout();
    private boolean comboMode;

    /**
     * Creates the section around the tier price editor.
     *
     * @param tierDtos the price tiers shown as inputs; prices are keyed by
     *                 tier id, so this list must stay stable for the life of
     *                 the section
     * @param delegate the owner form, used for feedback (e.g. delete guard)
     */
    public SkuSection(List<TierDto> tierDtos, ProductFormDelegate delegate) {
        this.tierDtos = tierDtos == null ? List.of() : tierDtos;
        this.delegate = delegate;

        root.addClassName("sku-section");
        root.setPadding(false);
        root.setSpacing(false);
        root.setWidthFull();

        header.addClassName("sku-section-header");
        header.setWidthFull();
        header.setPadding(false);
        header.setSpacing(true);
        header.setAlignItems(FlexComponent.Alignment.START);

        skuList.addClassName("sku-list");
        skuList.setWidthFull();
        skuList.setPadding(false);
        skuList.setSpacing(false);

        root.add(header, skuList);
        render();
    }

    /**
     * @return the root layout to place inside the SKU &amp; Pricing tab
     */
    public VerticalLayout getLayout() {
        return root;
    }

    /**
     * Switches the editor between the multi-SKU simple mode and the single
     * base-SKU combo mode.
     *
     * @param comboMode {@code true} for a combo product
     */
    public void setComboMode(boolean comboMode) {
        if (this.comboMode == comboMode) {
            return;
        }
        this.comboMode = comboMode;
        render();
    }

    public boolean isComboMode() {
        return comboMode;
    }

    /** Replaces all rows with the given product SKUs, or with a single empty row when null. */
    public void load(List<SkuDto> skuDtos) {
        skuItems.clear();
        if (skuDtos != null && !skuDtos.isEmpty()) {
            skuDtos.forEach(skuDto -> skuItems.add(toItem(skuDto)));
        } else {
            skuItems.add(toItem(null));
        }
        render();
        delegate.onContentChanged();
    }

    /**
     * Appends a new editable SKU row to the model and refreshes the editor.
     *
     * @param skuDto the existing SKU to seed the row with, or {@code null} to
     *               start from an empty row
     */
    public void addSku(SkuDto skuDto) {
        skuItems.add(toItem(skuDto));
        render();
        delegate.onContentChanged();
    }

    private SkuTreeItem toItem(SkuDto skuDto) {
        Map<Integer, Double> prices = new HashMap<>();
        tierDtos.forEach(tier -> prices.put(tier.getId(), priceByTier(skuDto, tier)));
        return SkuTreeItem.builder()
                .skuId(skuDto == null ? null : skuDto.getId())
                .skuName(skuDto == null ? "" : skuDto.getName())
                .skuDesc(skuDto == null ? "" : skuDto.getDescription())
                .tierPrices(prices)
                .build();
    }

    /**
     * @return {@code true} when at least one row has a non-blank SKU name,
     *         used as a prerequisite before attaching customizations
     */
    public boolean hasDefinedSku() {
        return skuItems.stream().anyMatch(item -> item.getSkuName() != null && !item.getSkuName().trim().isEmpty());
    }

    /**
     * Validates the editable rows before save: every SKU needs a name, and every
     * tier needs a price greater than zero. Problems are marked inline on the
     * offending field and the first one takes focus, so the operator is shown
     * where to fix the form instead of hunting for a toast.
     *
     * @return {@code true} when every row is valid
     */
    public boolean validate() {
        com.vaadin.flow.component.Component firstInvalid = null;
        for (SkuCardFields fields : cardFields) {
            boolean nameInvalid = fields.item.getSkuName() == null
                    || fields.item.getSkuName().trim().isEmpty();
            fields.nameField.setInvalid(nameInvalid);
            fields.nameField.setErrorMessage(nameInvalid ? Messages.get("validation.sku.name") : null);
            if (nameInvalid && firstInvalid == null) {
                firstInvalid = fields.nameField;
            }
            for (Map.Entry<Integer, NumberField> entry : fields.priceFields.entrySet()) {
                Double price = fields.item.getTierPrices().get(entry.getKey());
                boolean priceInvalid = price == null || price <= 0;
                NumberField field = entry.getValue();
                field.setInvalid(priceInvalid);
                field.setErrorMessage(priceInvalid ? Messages.get("validation.sku.price") : null);
                if (priceInvalid && firstInvalid == null) {
                    firstInvalid = field;
                }
            }
        }
        if (firstInvalid != null) {
            if (firstInvalid instanceof com.vaadin.flow.component.Focusable<?> focusable) {
                focusable.focus();
            }
            return false;
        }
        return true;
    }

    /**
     * The rows as they currently stand, unsaved edits included.
     *
     * <p>For read-only consumers such as the product preview. Unmodifiable on purpose: a
     * caller that only wants to look at the variants should not be handed the live list
     * to alter, and going through {@link #toSkuDtos()} instead would lose the tier
     * identities the preview needs to lay the matrix out.</p>
     *
     * @return the live variant rows, never {@code null}
     */
    public List<SkuTreeItem> skuItems() {
        return List.copyOf(skuItems);
    }

    /** Converts the editable rows into the payload expected by the product API. */
    public List<SkuDto> toSkuDtos() {
        List<SkuDto> skuDtos = new ArrayList<>();
        skuItems.forEach(item -> {
            SkuDto skuDto = new SkuDto();
            skuDto.setId(item.getSkuId());
            skuDto.setName(item.getSkuName() == null ? "" : item.getSkuName());
            skuDto.setDescription(item.getSkuDesc() == null ? "" : item.getSkuDesc());
            skuDto.setActive(true);

            List<SkuTierPriceDto> tierPrices = new ArrayList<>();
            item.getTierPrices().forEach((tierId, price) -> {
                SkuTierPriceDto skuTierPriceDto = new SkuTierPriceDto();
                skuTierPriceDto.setSkuId(skuDto.getId());
                skuTierPriceDto.setTierId(tierId);
                skuTierPriceDto.setPrice(price != null ? price : 0.0);
                tierPrices.add(skuTierPriceDto);
            });
            skuDto.setSkuTierPriceDtos(tierPrices);
            skuDtos.add(skuDto);
        });
        return skuDtos;
    }

    // --------------------------------------------------------------- rendering

    private void render() {
        header.removeAll();
        skuList.removeAll();
        cardFields.clear();
        renderHeader();
        for (int index = 0; index < skuItems.size(); index++) {
            skuList.add(skuCard(skuItems.get(index), index));
        }
    }

    private void renderHeader() {
        Span title = new Span(Messages.get(comboMode ? "sku.combo.title" : "sku.section.title"));
        title.addClassName("sku-section-title");
        Span hint = new Span(Messages.get(comboMode ? "sku.combo.hint" : "sku.section.hint"));
        hint.addClassName("sku-section-hint");

        VerticalLayout heading = new VerticalLayout(title, hint);
        heading.setPadding(false);
        heading.setSpacing(false);
        heading.addClassName("sku-section-heading");
        heading.setFlexGrow(1);
        heading.getElement().getStyle().remove("width");
        header.add(heading);

        if (!comboMode) {
            Button addButton = new Button(Messages.get("action.addSku"), VaadinIcon.PLUS.create());
            addButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            addButton.addClassName("sku-add-button");
            addButton.addClickListener(event -> addSku(null));
            header.add(addButton);
        }
    }

    private Div skuCard(SkuTreeItem item, int index) {
        Div card = new Div();
        card.addClassName("sku-card");
        if (comboMode) {
            card.addClassName("sku-card-base");
        }

        if (!comboMode) {
            card.add(cardHeader(item, index));
        }

        SkuCardFields fields = new SkuCardFields(item);
        cardFields.add(fields);
        card.add(cardFields(fields), priceGrid(fields));
        return card;
    }

    private HorizontalLayout cardHeader(SkuTreeItem item, int index) {
        Span title = new Span(Messages.get("sku.card.title", index + 1));
        title.addClassName("sku-card-title");

        HorizontalLayout cardHeader = new HorizontalLayout(title);
        cardHeader.addClassName("sku-card-header");
        cardHeader.setWidthFull();
        cardHeader.setPadding(false);
        cardHeader.setSpacing(true);
        cardHeader.setAlignItems(FlexComponent.Alignment.CENTER);
        cardHeader.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        if (skuItems.size() > MIN_SKUS) {
            Button remove = UiUtil.deleteButton(Messages.get("sku.remove"));
            remove.addClickListener(event -> removeSku(item));
            cardHeader.add(remove);
        }
        return cardHeader;
    }

    private Div cardFields(SkuCardFields fields) {
        SkuTreeItem item = fields.item;
        TextField nameField = new TextField(Messages.get("sku.field.name"));
        nameField.setPlaceholder(Messages.get("sku.field.namePlaceholder"));
        nameField.setValue(item.getSkuName() == null ? "" : item.getSkuName());
        nameField.setClearButtonVisible(true);
        nameField.setRequiredIndicatorVisible(true);
        nameField.setWidthFull();
        nameField.addClassName("sku-field");
        nameField.addValueChangeListener(event -> {
            item.setSkuName(event.getValue() == null ? "" : event.getValue());
            clearIfFixed(nameField);
            delegate.onContentChanged();
        });
        fields.nameField = nameField;

        TextField descField = new TextField(Messages.get("sku.field.description"));
        descField.setPlaceholder(Messages.get("sku.field.descriptionPlaceholder"));
        descField.setValue(item.getSkuDesc() == null ? "" : item.getSkuDesc());
        descField.setClearButtonVisible(true);
        descField.setWidthFull();
        descField.addClassName("sku-field");
        descField.addValueChangeListener(event -> {
            item.setSkuDesc(event.getValue() == null ? "" : event.getValue());
            delegate.onContentChanged();
        });

        Div row = new Div(nameField, descField);
        row.addClassName("sku-card-fields");
        return row;
    }

    private Div priceGrid(SkuCardFields fields) {
        Div priceGrid = new Div();
        priceGrid.addClassName("sku-price-grid");
        for (TierDto tier : tierDtos) {
            priceGrid.add(priceField(fields, tier));
        }
        return priceGrid;
    }

    private NumberField priceField(SkuCardFields fields, TierDto tier) {
        SkuTreeItem item = fields.item;
        NumberField field = new NumberField(tierLabel(tier));
        field.addClassNames("sku-price-field", "money-field");
        field.setWidthFull();
        field.setMin(0);
        field.setStep(500);
        field.setPlaceholder("0");
        field.setRequiredIndicatorVisible(true);
        field.setPrefixComponent(new Span(Messages.get("sku.price.currency")));
        Double current = item.getTierPrices().get(tier.getId());
        field.setValue(current == null || current <= 0 ? null : current);
        field.addValueChangeListener(event -> {
            double value = event.getValue() == null ? 0.0 : Math.max(0, event.getValue());
            item.getTierPrices().put(tier.getId(), value);
            clearIfFixed(field);
            delegate.onContentChanged();
        });
        fields.priceFields.put(tier.getId(), field);
        return field;
    }

    private static void clearIfFixed(NumberField field) {
        Double value = field.getValue();
        if (field.isInvalid() && value != null && value > 0) {
            field.setInvalid(false);
            field.setErrorMessage(null);
        }
    }

    private static void clearIfFixed(TextField field) {
        String value = field.getValue();
        if (field.isInvalid() && value != null && !value.trim().isEmpty()) {
            field.setInvalid(false);
            field.setErrorMessage(null);
        }
    }

    private static String tierLabel(TierDto tier) {
        return tier == null || tier.getName() == null || tier.getName().isBlank()
                ? Messages.get(Messages.Keys.LABEL_TIER)
                : tier.getName();
    }

    /**
     * @param skuDto  the SKU to look up
     * @param tierDto the tier to look up
     * @return the price for the given SKU and tier, or 0.0 when no price is set
     */
    private static Double priceByTier(SkuDto skuDto, TierDto tierDto) {
        if (skuDto == null || tierDto == null || skuDto.getSkuTierPriceDtos() == null) {
            return 0.0;
        }
        return skuDto.getSkuTierPriceDtos().stream()
                .filter(skuTierPriceDto -> tierDto.getId().equals(skuTierPriceDto.getTierId()))
                .map(SkuTierPriceDto::getPrice)
                .findFirst()
                .orElse(0.0);
    }

    /**
     * Removes the given row from the model, unless it is the last remaining row,
     * in which case a warning is shown and the action is rejected.
     *
     * @param skuTreeItem the row to remove
     */
    private void removeSku(SkuTreeItem skuTreeItem) {
        if (skuItems.size() <= MIN_SKUS) {
            delegate.showError(Messages.get("notification.sku.deleteRejected"));
            return;
        }
        skuItems.remove(skuTreeItem);
        render();
        delegate.onContentChanged();
    }

    /** Field references for one rendered SKU card. */
    private static final class SkuCardFields {
        private final SkuTreeItem item;
        private final Map<Integer, NumberField> priceFields = new LinkedHashMap<>();
        private TextField nameField;

        private SkuCardFields(SkuTreeItem item) {
            this.item = item;
        }
    }
}
