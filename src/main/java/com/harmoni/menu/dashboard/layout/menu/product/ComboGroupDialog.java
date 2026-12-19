package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;

/**
 * Edits a combo selection group's name, required flag, and selection bounds.
 */
public class ComboGroupDialog extends Dialog {

    private final ComboGroupDraft group;
    private final TextField nameField = new TextField(Messages.get("combo.group.name"));
    private final Checkbox requiredField = new Checkbox(Messages.get("combo.group.requiredLabel"));
    private final IntegerField minField = new IntegerField(Messages.get("label.minSelect"));
    private final IntegerField maxField = new IntegerField(Messages.get("label.maxSelect"));
    private final Span errorLabel = new Span();

    public ComboGroupDialog(ComboGroupDraft group, Runnable onSaved) {
        this.group = group;
        setHeaderTitle(Messages.get("dialog.comboGroup.title"));
        addClassName("combo-group-dialog");
        setWidth("480px");
        setMaxWidth("95vw");
        setModal(true);
        setCloseOnEsc(true);
        setCloseOnOutsideClick(false);

        nameField.setValue(group.getName() == null ? "" : group.getName());
        nameField.setWidthFull();
        nameField.setRequiredIndicatorVisible(true);
        nameField.setClearButtonVisible(true);

        requiredField.setValue(group.isRequired());
        requiredField.addValueChangeListener(event -> {
            if (event.getValue() && minField.getValue() != null && minField.getValue() < 1) {
                minField.setValue(1);
            }
        });

        minField.setValue(group.getMinSelect());
        minField.setMin(0);
        minField.setStepButtonsVisible(true);
        minField.setWidthFull();

        maxField.setValue(group.getMaxSelect());
        maxField.setMin(1);
        maxField.setStepButtonsVisible(true);
        maxField.setWidthFull();

        errorLabel.addClassName("combo-dialog-error");
        errorLabel.setVisible(false);

        HorizontalLayout bounds = new HorizontalLayout(minField, maxField);
        bounds.setWidthFull();
        bounds.setPadding(false);
        bounds.setSpacing(true);
        bounds.setFlexGrow(1, minField);
        bounds.setFlexGrow(1, maxField);

        VerticalLayout content = new VerticalLayout(nameField, requiredField, bounds, errorLabel);
        content.addClassName("combo-group-dialog-content");
        content.setPadding(false);
        content.setSpacing(true);
        // Keep list-level shortcuts such as "n" (new product) from firing while
        // the operator is typing a group name in the modal dialog.
        content.getElement().addEventListener("keydown", domEvent -> { }).stopPropagation();
        getElement().addEventListener("keydown", domEvent -> { }).stopPropagation();
        add(content);

        Button cancel = new Button(Messages.get(Messages.Keys.ACTION_CANCEL), event -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        Button apply = new Button(Messages.get(Messages.Keys.ACTION_SAVE), event -> {
            if (applyChanges()) {
                close();
                if (onSaved != null) {
                    onSaved.run();
                }
            }
        });
        apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(cancel, apply);
    }

    /**
     * Validates and writes the fields back into the group.
     *
     * @return {@code true} when the values were valid and applied
     */
    boolean applyChanges() {
        String name = nameField.getValue() == null ? "" : nameField.getValue().trim();
        Integer min = minField.getValue();
        Integer max = maxField.getValue();
        int minValue = min == null ? 0 : min;
        int maxValue = max == null ? 0 : max;

        if (name.isEmpty()) {
            showError(Messages.get("validation.combo.group.name"));
            return false;
        }
        if (minValue < 0 || maxValue < 1 || minValue > maxValue) {
            showError(Messages.get("validation.combo.group.range"));
            return false;
        }
        if (requiredField.getValue() && minValue < 1) {
            showError(Messages.get("validation.combo.group.requiredMin"));
            return false;
        }

        group.setName(name);
        group.setRequired(requiredField.getValue());
        group.setMinSelect(minValue);
        group.setMaxSelect(maxValue);
        return true;
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    TextField nameField() {
        return nameField;
    }

    Checkbox requiredField() {
        return requiredField;
    }

    IntegerField minField() {
        return minField;
    }

    IntegerField maxField() {
        return maxField;
    }
}
