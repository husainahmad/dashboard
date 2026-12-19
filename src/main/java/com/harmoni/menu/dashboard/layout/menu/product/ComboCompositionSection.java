package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.ProductComboGroupDto;
import com.harmoni.menu.dashboard.dto.ProductComboGroupItemDto;
import com.harmoni.menu.dashboard.dto.ProductComboPriceRuleDto;
import com.harmoni.menu.dashboard.dto.ProductComboUpsertDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.model.ComboPriceRuleType;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientMenuService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Combo Composition builder rendered inside the existing product editor tab.
 * Owns the in-memory draft groups and components; every edit calls the owner's
 * change callback so pricing, preview, and dirty state stay in sync.
 */
public class ComboCompositionSection {

    private static final int COLLAPSED_PREVIEW_LIMIT = 4;

    private final Runnable onChange;
    private final ProductFormDelegate delegate;
    private final AsyncRestClientMenuService asyncRestClientMenuService;
    private final Integer brandId;
    private final List<TierDto> tierDtos;
    private final List<ComboGroupDraft> groups = new ArrayList<>();
    private final VerticalLayout root = new VerticalLayout();
    private final VerticalLayout groupHost = new VerticalLayout();

    public ComboCompositionSection(Runnable onChange) {
        this(null, null, null, List.of(), onChange);
    }

    public ComboCompositionSection(ProductFormDelegate delegate,
                                   AsyncRestClientMenuService asyncRestClientMenuService,
                                   Integer brandId,
                                   List<TierDto> tierDtos,
                                   Runnable onChange) {
        this.delegate = delegate;
        this.asyncRestClientMenuService = asyncRestClientMenuService;
        this.brandId = brandId;
        this.tierDtos = tierDtos == null ? List.of() : List.copyOf(tierDtos);
        this.onChange = onChange == null ? () -> { } : onChange;

        root.addClassName("combo-section");
        root.setPadding(false);
        root.setSpacing(true);
        root.setWidthFull();

        groupHost.addClassName("combo-groups");
        groupHost.setPadding(false);
        groupHost.setSpacing(true);
        groupHost.setWidthFull();

        root.add(groupHost);
        render();
    }

    public VerticalLayout getLayout() {
        return root;
    }

    /**
     * @return the current groups in display order
     */
    public List<ComboGroupDraft> groups() {
        return List.copyOf(groups);
    }

    /**
     * Converts the builder drafts into the combo payload accepted by the product
     * create/update endpoints. Negative temporary ids let the backend resolve
     * price-rule references to the rows it inserts in the same transaction.
     */
    public ProductComboUpsertDto toUpsertDto() {
        ProductComboUpsertDto upsert = new ProductComboUpsertDto();
        int groupRef = -1;
        int itemRef = -1;
        int priority = 0;
        for (int groupIndex = 0; groupIndex < groups.size(); groupIndex++) {
            ComboGroupDraft draft = groups.get(groupIndex);
            ProductComboGroupDto groupDto = new ProductComboGroupDto();
            groupDto.setId(groupRef--);
            groupDto.setName(draft.getName());
            groupDto.setRequired(draft.isRequired());
            groupDto.setMinSelect(draft.getMinSelect());
            groupDto.setMaxSelect(draft.getMaxSelect());
            groupDto.setSortOrder(groupIndex);

            int itemOrder = 0;
            for (ComboComponentDraft component : draft.getComponents()) {
                int tempItemId = itemRef--;
                int quantity = Math.max(1, component.getQuantity());
                ProductComboGroupItemDto itemDto = new ProductComboGroupItemDto();
                itemDto.setId(tempItemId);
                itemDto.setComponentProductId(component.getProductId());
                itemDto.setComponentSkuId(component.getSkuId());
                itemDto.setDefaultQty(quantity);
                itemDto.setMinQty(quantity);
                itemDto.setMaxQty(quantity);
                itemDto.setSortOrder(itemOrder++);
                groupDto.getItems().add(itemDto);

                if (component.getExtraCharge() > 0) {
                    ProductComboPriceRuleDto rule = new ProductComboPriceRuleDto();
                    rule.setGroupId(groupDto.getId());
                    rule.setItemId(tempItemId);
                    rule.setRuleType(ComboPriceRuleType.EXTRA_CHARGE);
                    rule.setAmount(BigDecimal.valueOf(component.getExtraCharge()));
                    rule.setPriority(priority++);
                    upsert.getPriceRules().add(rule);
                }
            }
            upsert.getGroups().add(groupDto);
        }
        return upsert;
    }

    /**
     * Loads saved combo groups from a product response into builder drafts.
     */
    public void loadFromGroups(List<ProductComboGroupDto> groupDtos) {
        groups.clear();
        if (groupDtos != null) {
            for (ProductComboGroupDto groupDto : groupDtos) {
                if (groupDto == null) {
                    continue;
                }
                ComboGroupDraft draft = new ComboGroupDraft();
                draft.setName(groupDto.getName());
                draft.setRequired(Boolean.TRUE.equals(groupDto.getRequired()));
                draft.setMinSelect(groupDto.getMinSelect() == null ? 0 : groupDto.getMinSelect());
                draft.setMaxSelect(groupDto.getMaxSelect() == null ? 1 : groupDto.getMaxSelect());
                draft.setExpanded(false);
                if (groupDto.getItems() != null) {
                    for (ProductComboGroupItemDto itemDto : groupDto.getItems()) {
                        if (itemDto == null) {
                            continue;
                        }
                        ComboComponentDraft component = new ComboComponentDraft();
                        component.setProductId(itemDto.getComponentProductId());
                        component.setSkuId(itemDto.getComponentSkuId());
                        component.setName(itemDto.getComponentProductName() == null
                                ? (itemDto.getComponentProductId() == null ? "" : "Product #" + itemDto.getComponentProductId())
                                : itemDto.getComponentProductName());
                        component.setSku(itemDto.getComponentSkuName() == null
                                ? (itemDto.getComponentSkuId() == null ? "" : "SKU #" + itemDto.getComponentSkuId())
                                : itemDto.getComponentSkuName());
                        component.setQuantity(itemDto.getDefaultQty() == null ? 1 : Math.max(1, itemDto.getDefaultQty()));
                        component.setExtraCharge(itemDto.getExtraCharge() == null
                                ? 0
                                : itemDto.getExtraCharge().doubleValue());
                        draft.getComponents().add(component);
                    }
                }
                groups.add(draft);
            }
        }
        render();
    }

    /**
     * Adds a new optional 0–1 selection group and expands it.
     */
    public void addGroup() {
        addGroupInternal();
        render();
        onChange.run();
    }

    private ComboGroupDraft addGroupInternal() {
        ComboGroupDraft group = new ComboGroupDraft();
        group.setName(Messages.get("combo.group.new"));
        group.setRequired(false);
        group.setMinSelect(0);
        group.setMaxSelect(1);
        group.setExpanded(true);
        groups.add(group);
        return group;
    }

    /**
     * Adds a simple component option to a group, ignoring duplicates and combo options.
     */
    void addComponent(ComboGroupDraft group, ComboProductOption option) {
        if (group == null || option == null || !option.isSimple()) {
            return;
        }
        boolean alreadyPresent = group.getComponents().stream()
                .anyMatch(component -> Objects.equals(component.getProductId(), option.productId()));
        if (alreadyPresent) {
            return;
        }
        group.getComponents().add(new ComboComponentDraft(option));
        render();
        onChange.run();
    }

    void removeGroup(int index) {
        if (index < 0 || index >= groups.size()) {
            return;
        }
        groups.remove(index);
        render();
        onChange.run();
    }

    void moveGroup(int index, int delta) {
        int target = index + delta;
        if (index < 0 || index >= groups.size() || target < 0 || target >= groups.size()) {
            return;
        }
        ComboGroupDraft moved = groups.remove(index);
        groups.add(target, moved);
        render();
        onChange.run();
    }

    void removeComponent(ComboGroupDraft group, ComboComponentDraft component) {
        if (group == null || component == null) {
            return;
        }
        if (group.getComponents().remove(component)) {
            render();
            onChange.run();
        }
    }

    void moveComponent(ComboGroupDraft group, int index, int delta) {
        if (group == null) {
            return;
        }
        int target = index + delta;
        List<ComboComponentDraft> components = group.getComponents();
        if (index < 0 || index >= components.size() || target < 0 || target >= components.size()) {
            return;
        }
        ComboComponentDraft moved = components.remove(index);
        components.add(target, moved);
        render();
        onChange.run();
    }

    private void render() {
        groupHost.removeAll();
        groupHost.add(toolbar());
        if (groups.isEmpty()) {
            groupHost.add(emptyState());
            return;
        }
        for (int index = 0; index < groups.size(); index++) {
            groupHost.add(groupCard(groups.get(index), index));
        }
    }

    private HorizontalLayout toolbar() {
        Span title = new Span(Messages.get("combo.groups.title"));
        title.addClassName("combo-groups-title");

        Button addGroup = new Button(Messages.get("action.addGroup"), new Icon(VaadinIcon.PLUS));
        addGroup.addClassName("combo-add-group");
        addGroup.addThemeVariants(ButtonVariant.LUMO_SMALL);
        addGroup.addClickListener(event -> addGroup());

        HorizontalLayout toolbar = new HorizontalLayout(title, addGroup);
        toolbar.addClassName("combo-groups-toolbar");
        toolbar.setWidthFull();
        toolbar.setPadding(false);
        toolbar.setSpacing(true);
        toolbar.setAlignItems(FlexComponent.Alignment.CENTER);
        toolbar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        return toolbar;
    }

    private Div emptyState() {
        Div empty = new Div();
        empty.addClassName("combo-empty");
        Icon icon = VaadinIcon.CUBES.create();
        icon.addClassName("combo-empty-icon");
        Span title = new Span(Messages.get("combo.empty.title"));
        title.addClassName("combo-empty-title");
        Span hint = new Span(Messages.get("combo.empty"));
        hint.addClassName("combo-empty-hint");
        empty.add(icon, title, hint);
        return empty;
    }

    private Div groupCard(ComboGroupDraft group, int index) {
        Div card = new Div();
        card.addClassName("combo-group-card");
        card.addClassName(group.isExpanded() ? "expanded" : "collapsed");
        card.add(groupHeader(group, index));
        if (group.isExpanded()) {
            card.add(groupBody(group));
        }
        return card;
    }

    private HorizontalLayout groupHeader(ComboGroupDraft group, int index) {
        Span name = new Span(group.getName() == null || group.getName().isBlank()
                ? Messages.get("combo.group.new")
                : group.getName());
        name.addClassName("combo-group-name");

        Span badge = new Span(ComboFormatting.requiredBadge(group));
        badge.addClassName("combo-badge");
        badge.addClassName(group.isRequired() ? "required" : "optional");

        HorizontalLayout titleLine = new HorizontalLayout(name, badge);
        titleLine.setPadding(false);
        titleLine.setSpacing(true);
        titleLine.setAlignItems(FlexComponent.Alignment.CENTER);
        titleLine.addClassName("combo-group-title-line");

        Span rule = new Span(ComboFormatting.selectionRuleText(group));
        rule.addClassName("combo-group-rule");
        Span count = new Span(Messages.get("combo.group.optionsCount", group.getComponents().size()));
        count.addClassName("combo-group-count");

        HorizontalLayout metaLine = new HorizontalLayout(rule, count);
        metaLine.setPadding(false);
        metaLine.setSpacing(true);
        metaLine.setAlignItems(FlexComponent.Alignment.CENTER);
        metaLine.addClassName("combo-group-rule-line");

        VerticalLayout title = new VerticalLayout(titleLine, metaLine);
        title.setPadding(false);
        title.setSpacing(false);
        title.setFlexGrow(1);
        releaseDefaultWidth(title);
        title.addClassName("combo-group-title");

        HorizontalLayout preview = collapsedPreview(group);

        Button expand = iconButton(
                group.isExpanded() ? VaadinIcon.CHEVRON_DOWN : VaadinIcon.CHEVRON_RIGHT,
                Messages.get(group.isExpanded() ? "combo.group.collapse" : "combo.group.expand"),
                () -> {
                    group.setExpanded(!group.isExpanded());
                    render();
                });
        expand.getElement().setAttribute("aria-expanded", Boolean.toString(group.isExpanded()));

        Button edit = iconButton(VaadinIcon.PENCIL, Messages.get("combo.group.edit"),
                () -> new ComboGroupDialog(group, () -> {
                    render();
                    onChange.run();
                }).open());
        Button delete = iconButton(VaadinIcon.TRASH, Messages.get("combo.group.delete"),
                () -> UiUtil.confirmDelete(
                        Messages.get("dialog.confirmDeleteComboGroup", group.getName()),
                        () -> removeGroup(index)));

        HorizontalLayout actions = new HorizontalLayout(expand, edit, delete);
        actions.setClassName("combo-group-actions");
        actions.setPadding(false);
        actions.setSpacing(false);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);

        Div leading = groupLeadingThumb(group);

        HorizontalLayout header = new HorizontalLayout(leading, title, preview, actions);
        header.addClassName("combo-group-header");
        header.setWidthFull();
        header.setPadding(false);
        header.setSpacing(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setFlexGrow(1, title);
        return header;
    }

    private Div groupLeadingThumb(ComboGroupDraft group) {
        Div leading = new Div();
        leading.addClassName("combo-group-leading");
        ComboComponentDraft first = group.getComponents().isEmpty() ? null : group.getComponents().get(0);
        String url = first == null ? null : first.getImageUrl();
        if (url != null && !url.isBlank()) {
            Image image = new Image(url, first.getName() == null ? "" : first.getName());
            image.addClassName("combo-group-leading-image");
            leading.add(image);
        } else {
            Icon icon = VaadinIcon.CUTLERY.create();
            icon.addClassName("combo-group-leading-icon");
            leading.add(icon);
        }
        return leading;
    }

    private HorizontalLayout collapsedPreview(ComboGroupDraft group) {
        HorizontalLayout preview = new HorizontalLayout();
        preview.addClassName("combo-group-preview");
        preview.setPadding(false);
        preview.setSpacing(false);
        preview.setAlignItems(FlexComponent.Alignment.CENTER);

        List<ComboComponentDraft> components = group.getComponents();
        int shown = Math.min(COLLAPSED_PREVIEW_LIMIT, components.size());
        for (int i = 0; i < shown; i++) {
            preview.add(thumbnailChip(components.get(i)));
        }
        if (components.size() > shown) {
            Span more = new Span(Messages.get("combo.group.more", components.size() - shown));
            more.addClassName("combo-group-more");
            preview.add(more);
        }

        if (group.isExpanded() && !components.isEmpty()) {
            Span available = new Span(Messages.get("combo.group.optionsAvailable", components.size()));
            available.addClassName("combo-group-available");
            preview.add(available);
        }
        preview.setVisible(components.size() > 0 || group.isExpanded());
        return preview;
    }

    private Div thumbnailChip(ComboComponentDraft component) {
        Div chip = new Div();
        chip.addClassName("combo-group-thumb");
        String url = component.getImageUrl();
        if (url != null && !url.isBlank()) {
            Image image = new Image(url, component.getName() == null ? "" : component.getName());
            image.addClassName("combo-group-thumb-image");
            chip.add(image);
        } else {
            Icon icon = VaadinIcon.CUTLERY.create();
            icon.addClassName("combo-group-thumb-icon");
            chip.add(icon);
        }
        return chip;
    }

    private VerticalLayout groupBody(ComboGroupDraft group) {
        VerticalLayout body = new VerticalLayout();
        body.addClassName("combo-group-body");
        body.setPadding(false);
        body.setSpacing(false);
        body.setWidthFull();
        body.setAlignItems(FlexComponent.Alignment.STRETCH);

        if (group.getComponents().isEmpty()) {
            Div empty = new Div();
            empty.addClassName("combo-group-empty");
            Icon icon = VaadinIcon.INFO_CIRCLE.create();
            icon.addClassName("combo-group-empty-icon");
            Span title = new Span(Messages.get("combo.group.empty.title"));
            title.addClassName("combo-group-empty-title");
            Span hint = new Span(Messages.get("combo.group.empty"));
            hint.addClassName("combo-group-empty-hint");
            empty.add(icon, title, hint);
            body.add(empty);
        } else {
            for (int i = 0; i < group.getComponents().size(); i++) {
                body.add(componentRow(group, group.getComponents().get(i), i));
            }
        }

        Button addComponent = new Button(Messages.get("action.addComponent"),
                new Icon(VaadinIcon.PLUS));
        addComponent.addClassName("combo-add-component");
        addComponent.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        addComponent.addClickListener(event -> openComponentSelector(group));
        body.add(addComponent);
        return body;
    }

    private void openComponentSelector(ComboGroupDraft group) {
        if (asyncRestClientMenuService == null || brandId == null || brandId <= 0) {
            if (delegate != null) {
                delegate.showError(Messages.get("dialog.comboComponent.brandRequired"));
            }
            return;
        }
        Set<Integer> excluded = group.getComponents().stream()
                .map(ComboComponentDraft::getProductId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ComboComponentSelectorDialog dialog = new ComboComponentSelectorDialog(
                asyncRestClientMenuService, brandId, tierDtos, delegate, excluded,
                option -> addComponent(group, option));
        dialog.open();
    }

    private HorizontalLayout componentRow(ComboGroupDraft group, ComboComponentDraft component, int index) {
        HorizontalLayout row = new HorizontalLayout();
        row.addClassName("combo-component-row");
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(true);
        row.setAlignItems(FlexComponent.Alignment.CENTER);

        Span name = new Span(component.getName());
        name.addClassName("combo-component-name");
        Span sku = new Span(component.getSku());
        sku.addClassName("combo-component-sku");
        VerticalLayout info = new VerticalLayout(name, sku);
        info.setPadding(false);
        info.setSpacing(false);
        info.setFlexGrow(1);
        releaseDefaultWidth(info);
        info.addClassName("combo-component-info");

        IntegerField quantity = new IntegerField();
        quantity.setValue(component.getQuantity());
        quantity.setMin(1);
        quantity.setWidth("84px");
        quantity.addClassName("combo-qty-field");
        quantity.getElement().setAttribute("aria-label", Messages.get("combo.component.quantity"));
        quantity.addValueChangeListener(event -> {
            int value = event.getValue() == null ? 1 : Math.max(1, event.getValue());
            component.setQuantity(value);
            onChange.run();
        });
        VerticalLayout qtyBox = new VerticalLayout(caption(Messages.get("combo.component.quantity")), quantity);
        qtyBox.setPadding(false);
        qtyBox.setSpacing(false);
        releaseDefaultWidth(qtyBox);
        qtyBox.addClassName("combo-field-box");

        NumberField extra = new NumberField();
        extra.setValue(component.getExtraCharge());
        extra.setMin(0);
        extra.setStep(500);
        extra.setWidth("128px");
        extra.addClassName("combo-extra-field");
        extra.addClassName("money-field");
        extra.getElement().setAttribute("aria-label", Messages.get("combo.component.extraCharge"));
        extra.addValueChangeListener(event -> {
            double value = event.getValue() == null ? 0 : Math.max(0, event.getValue());
            component.setExtraCharge(value);
            onChange.run();
        });
        VerticalLayout extraBox = new VerticalLayout(caption(Messages.get("combo.component.extraCharge")), extra);
        extraBox.setPadding(false);
        extraBox.setSpacing(false);
        releaseDefaultWidth(extraBox);
        extraBox.addClassName("combo-field-box");

        Button up = iconButton(VaadinIcon.ARROW_UP, Messages.get("combo.component.moveUp"),
                () -> moveComponent(group, index, -1));
        up.setEnabled(index > 0);
        Button down = iconButton(VaadinIcon.ARROW_DOWN, Messages.get("combo.component.moveDown"),
                () -> moveComponent(group, index, 1));
        down.setEnabled(index < group.getComponents().size() - 1);
        Button remove = iconButton(VaadinIcon.CLOSE_SMALL, Messages.get("combo.component.remove"),
                () -> removeComponent(group, component));

        HorizontalLayout actions = new HorizontalLayout(up, down, remove);
        actions.setPadding(false);
        actions.setSpacing(false);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.addClassName("combo-component-actions");

        row.add(info, qtyBox, extraBox, actions);
        return row;
    }

    private static void releaseDefaultWidth(Component component) {
        component.getElement().getStyle().remove("width");
    }

    private Span caption(String text) {
        Span span = new Span(text);
        span.addClassName("combo-field-caption");
        return span;
    }

    private Button iconButton(VaadinIcon icon, String tooltip, Runnable action) {
        Button button = new Button(icon.create());
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        button.addClassName("combo-icon-button");
        button.getElement().setAttribute("aria-label", tooltip);
        button.getElement().setAttribute("title", tooltip);
        button.addClickListener(event -> action.run());
        return button;
    }
}
