package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Read-only pricing strip shown under the combo SKU grid. It mirrors the
 * illustrative range rendered in the preview.
 */
public class ComboPricingSummary extends Div {

    private final Span baseValue = new Span();
    private final Span minValue = new Span();
    private final Span maxValue = new Span();
    private final Span noteLabel = new Span();

    public ComboPricingSummary() {
        addClassName("combo-pricing-summary");

        Span title = new Span(Messages.get("combo.pricing.title"));
        title.addClassName("combo-pricing-title");

        HorizontalLayout figures = new HorizontalLayout(
                figure(Messages.get("combo.pricing.base"), baseValue),
                figure(Messages.get("combo.pricing.min"), minValue),
                figure(Messages.get("combo.pricing.max"), maxValue));
        figures.addClassName("combo-pricing-figures");
        figures.setPadding(false);
        figures.setSpacing(true);
        figures.setWidthFull();

        noteLabel.addClassName("combo-pricing-note");

        add(title, figures, noteLabel);
        update(null);
    }

    private VerticalLayout figure(String caption, Span value) {
        Span captionSpan = new Span(caption);
        captionSpan.addClassName("combo-pricing-caption");
        value.addClassName("combo-pricing-value");
        VerticalLayout box = new VerticalLayout(captionSpan, value);
        box.addClassName("combo-pricing-figure");
        box.setPadding(false);
        box.setSpacing(false);
        box.getElement().getStyle().remove("width");
        return box;
    }

    /**
     * Updates the summary from the live calculator result.
     */
    public void update(ComboPriceRange range) {
        if (range == null) {
            baseValue.setText("-");
            minValue.setText("-");
            maxValue.setText("-");
            noteLabel.setText(Messages.get("combo.pricing.incomplete"));
            noteLabel.setVisible(true);
            return;
        }
        baseValue.setText(range.hasBasePrice() ? UiUtil.rupiah(range.basePrice()) : "-");
        if (range.isComplete()) {
            minValue.setText(UiUtil.rupiah(range.minPrice()));
            maxValue.setText(UiUtil.rupiah(range.maxPrice()));
        } else {
            minValue.setText("-");
            maxValue.setText("-");
        }
        if (!range.isComplete()) {
            noteLabel.setText(Messages.get(range.issues().get(0)));
            noteLabel.setVisible(true);
        } else if (range.tierName() != null && !range.tierName().isBlank()) {
            noteLabel.setText(Messages.get("combo.pricing.tierNote", range.tierName()));
            noteLabel.setVisible(true);
        } else {
            noteLabel.setVisible(false);
        }
    }

    Span baseValue() {
        return baseValue;
    }

    Span minValue() {
        return minValue;
    }

    Span maxValue() {
        return maxValue;
    }
}
