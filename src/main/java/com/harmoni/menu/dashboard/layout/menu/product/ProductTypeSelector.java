package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Product type chooser rendered as two selectable cards. Each card keeps a
 * native button overlay so clicking and keyboard navigation stay accessible.
 */
public class ProductTypeSelector extends HorizontalLayout {

    private final Map<ProductType, Button> buttons = new EnumMap<>(ProductType.class);
    private final Map<ProductType, Div> cards = new EnumMap<>(ProductType.class);
    private final List<Consumer<ProductType>> listeners = new ArrayList<>();
    private ProductType value = ProductType.SIMPLE;

    public ProductTypeSelector() {
        addClassName("product-type-selector");
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getElement().setAttribute("role", "radiogroup");
        getElement().setAttribute("aria-label", Messages.get("label.productType"));

        for (ProductType type : ProductType.values()) {
            Div card = new Div();
            card.addClassName("product-type-card");
            card.getElement().setAttribute("role", "presentation");

            Icon icon = (type == ProductType.COMBO ? VaadinIcon.CUBES : VaadinIcon.CUBE).create();
            icon.addClassName("product-type-card-icon");
            Div iconBox = new Div(icon);
            iconBox.addClassName("product-type-card-icon-box");

            Span title = new Span(labelFor(type));
            title.addClassName("product-type-card-title");
            Span subtitle = new Span(hintFor(type));
            subtitle.addClassName("product-type-card-subtitle");
            VerticalLayout text = new VerticalLayout(title, subtitle);
            text.setPadding(false);
            text.setSpacing(false);
            text.getElement().getStyle().remove("width");
            text.addClassName("product-type-card-text");

            Div radio = new Div();
            radio.addClassName("product-type-card-radio");

            card.add(iconBox, text, radio);

            Button button = new Button(labelFor(type));
            button.addClassName("product-type-control");
            button.getElement().setAttribute("role", "radio");
            button.getElement().setAttribute("aria-label", labelFor(type));
            button.addClickListener(event -> setValue(type, true));
            card.add(button);

            cards.put(type, card);
            buttons.put(type, button);
            add(card);
        }
        paintSelection();
    }

    public ProductType getValue() {
        return value;
    }

    public void setValue(ProductType newValue) {
        setValue(newValue, false);
    }

    private void setValue(ProductType newValue, boolean fire) {
        ProductType normalized = newValue == null ? ProductType.SIMPLE : newValue;
        boolean changed = normalized != value;
        value = normalized;
        paintSelection();
        if (fire && changed) {
            listeners.forEach(listener -> listener.accept(value));
        }
    }

    /**
     * Registers a callback fired only when the operator picks another type.
     */
    public void addTypeChangeListener(Consumer<ProductType> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    Button buttonFor(ProductType type) {
        return buttons.get(type);
    }

    private void paintSelection() {
        buttons.forEach((type, button) -> {
            boolean selected = type == value;
            Div card = cards.get(type);
            if (selected) {
                button.addClassName("selected");
                card.addClassName("selected");
            } else {
                button.removeClassName("selected");
                card.removeClassName("selected");
            }
            button.getElement().setAttribute("aria-checked", Boolean.toString(selected));
            card.getElement().setAttribute("aria-checked", Boolean.toString(selected));
        });
    }

    static String labelFor(ProductType type) {
        return Messages.get(type == ProductType.COMBO ? "product.type.combo" : "product.type.simple");
    }

    static String hintFor(ProductType type) {
        return Messages.get(type == ProductType.COMBO ? "product.type.comboHint" : "product.type.simpleHint");
    }
}
