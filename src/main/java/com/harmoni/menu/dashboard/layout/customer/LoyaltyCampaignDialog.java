package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.LoyaltyCampaignDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.data.rest.RestClientCustomerService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Modal form for creating a recurring paid-order loyalty campaign.
 *
 * <p>The form is split into campaign, reward and schedule sections so the
 * trigger (paid orders) is not confused with the reward (discount), and the
 * selected brand from the page toolbar is shown read-only rather than asked
 * for twice.</p>
 */
public class LoyaltyCampaignDialog extends Dialog {

    private final RestClientCustomerService writeClient;
    private final BrandDto brand;
    private final Runnable onSaved;

    private final TextField brandField = new TextField(Messages.get("loyalty.field.brand"));
    private final TextField code = new TextField(Messages.get("loyalty.field.code"));
    private final TextField name = new TextField(Messages.get("loyalty.field.name"));
    private final IntegerField threshold = new IntegerField(Messages.get("loyalty.field.threshold"));
    private final ComboBox<String> discountType =
            new ComboBox<>(Messages.get("loyalty.field.discountType"));
    private final BigDecimalField discountValue =
            new BigDecimalField(Messages.get("loyalty.field.discountValue"));
    private final DatePicker startDate = new DatePicker(Messages.get("loyalty.field.start"));
    private final DatePicker endDate = new DatePicker(Messages.get("loyalty.field.end"));
    private final Button save = new Button(Messages.get("loyalty.dialog.create"));

    public LoyaltyCampaignDialog(RestClientCustomerService writeClient, BrandDto brand,
                                 Runnable onSaved) {
        this.writeClient = writeClient;
        this.brand = brand;
        this.onSaved = onSaved;

        setHeaderTitle(Messages.get("loyalty.dialog.title.create"));
        setWidth("600px");

        configureFields();
        add(form());

        Button cancel = new Button(Messages.get(Messages.Keys.ACTION_CANCEL), event -> close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(event -> save());
        getFooter().add(cancel, save);
    }

    private void configureFields() {
        brandField.setValue(brand == null ? "" : brand.getName());
        brandField.setReadOnly(true);
        brandField.setWidthFull();

        code.setRequired(true);
        code.setWidthFull();
        code.setClearButtonVisible(true);
        code.getElement().setAttribute("autocomplete", "off");

        name.setRequired(true);
        name.setWidthFull();
        name.setClearButtonVisible(true);
        name.getElement().setAttribute("autocomplete", "off");

        threshold.setRequired(true);
        threshold.setMin(1);
        threshold.setMax(100_000);
        threshold.setValue(10);
        threshold.setStepButtonsVisible(true);
        threshold.setHelperText(Messages.get("loyalty.field.threshold.helper"));

        discountType.setRequired(true);
        discountType.setItems(LoyaltyCampaignRules.PERCENTAGE, LoyaltyCampaignRules.FIXED_AMOUNT);
        discountType.setItemLabelGenerator(LoyaltyCampaignRules::discountTypeLabel);
        discountType.setValue(LoyaltyCampaignRules.PERCENTAGE);
        discountType.setWidthFull();
        discountType.addValueChangeListener(event -> updateDiscountAffordance());

        discountValue.setRequired(true);
        discountValue.setWidthFull();
        discountValue.setValue(new BigDecimal("10"));
        updateDiscountAffordance();

        startDate.setWidthFull();
        endDate.setWidthFull();
        startDate.setHelperText(Messages.get("loyalty.field.schedule.helper"));
        endDate.setHelperText(Messages.get("loyalty.field.schedule.helper"));
        endDate.addValueChangeListener(event -> endDate.setInvalid(false));
    }

    private void updateDiscountAffordance() {
        boolean percentage = LoyaltyCampaignRules.PERCENTAGE.equals(discountType.getValue());
        discountValue.setSuffixComponent(percentage ? new Span("%") : null);
        discountValue.setHelperText(Messages.get(percentage
                ? "loyalty.field.discountValue.percentHelper"
                : "loyalty.field.discountValue.amountHelper"));
    }

    private VerticalLayout form() {
        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        FormLayout campaign = new FormLayout(brandField, code, name, threshold);
        campaign.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2));
        campaign.setColspan(brandField, 2);

        FormLayout reward = new FormLayout(discountType, discountValue);
        reward.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2));

        FormLayout schedule = new FormLayout(startDate, endDate);
        schedule.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("480px", 2));

        body.add(section(Messages.get("loyalty.dialog.section.campaign")), campaign,
                section(Messages.get("loyalty.dialog.section.reward")), reward,
                section(Messages.get("loyalty.dialog.section.schedule")), schedule);
        return body;
    }

    private H3 section(String text) {
        H3 heading = new H3(text);
        heading.addClassName("loyalty-form-section");
        return heading;
    }

    private void save() {
        if (brand == null || brand.getId() == null) {
            UiUtil.error(Messages.get("loyalty.validation.brand"));
            return;
        }
        if (!validate()) {
            return;
        }
        LoyaltyCampaignDto dto = LoyaltyCampaignDto.builder()
                .code(code.getValue().trim())
                .name(name.getValue().trim())
                .brandId(brand.getId())
                .discountType(discountType.getValue())
                .discountValue(discountValue.getValue())
                .threshold(threshold.getValue())
                .startAt(toStartInstant(startDate.getValue()))
                .endAt(toEndInstant(endDate.getValue()))
                .build();

        save.setEnabled(false);
        writeClient.createLoyaltyCampaign(dto).subscribe(
                saved -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    UiUtil.success(Messages.get("loyalty.created"));
                    close();
                    if (onSaved != null) {
                        onSaved.run();
                    }
                }),
                error -> UiUtil.safeAccess(getUI().orElse(null), () -> {
                    save.setEnabled(true);
                    UiUtil.error(Messages.get("loyalty.createFailed"));
                }));
    }

    private boolean validate() {
        clearInvalid();
        boolean valid = true;

        if (code.isEmpty() || code.getValue().trim().length() < 3) {
            code.setInvalid(true);
            code.setErrorMessage(Messages.get(code.isEmpty()
                    ? "loyalty.validation.codeRequired" : "loyalty.validation.codeMin"));
            valid = false;
        }
        if (name.isEmpty() || name.getValue().trim().length() < 3) {
            name.setInvalid(true);
            name.setErrorMessage(Messages.get(name.isEmpty()
                    ? "loyalty.validation.nameRequired" : "loyalty.validation.nameMin"));
            valid = false;
        }
        if (!LoyaltyCampaignRules.thresholdValid(threshold.getValue())) {
            threshold.setInvalid(true);
            threshold.setErrorMessage(Messages.get("loyalty.validation.threshold"));
            valid = false;
        }
        if (discountType.getValue() == null) {
            discountType.setInvalid(true);
            discountType.setErrorMessage(Messages.get("loyalty.validation.discountType"));
            valid = false;
        } else if (LoyaltyCampaignRules.PERCENTAGE.equals(discountType.getValue())
                && !LoyaltyCampaignRules.percentageInRange(discountValue.getValue())) {
            discountValue.setInvalid(true);
            discountValue.setErrorMessage(Messages.get("loyalty.validation.percentageRange"));
            valid = false;
        } else if (LoyaltyCampaignRules.FIXED_AMOUNT.equals(discountType.getValue())
                && !LoyaltyCampaignRules.amountValid(discountValue.getValue())) {
            discountValue.setInvalid(true);
            discountValue.setErrorMessage(Messages.get("loyalty.validation.discountValue"));
            valid = false;
        }
        if (!LoyaltyCampaignRules.dateRangeValid(startDate.getValue(), endDate.getValue())) {
            endDate.setInvalid(true);
            endDate.setErrorMessage(Messages.get("loyalty.validation.dateRange"));
            valid = false;
        }
        return valid;
    }

    private void clearInvalid() {
        code.setInvalid(false);
        code.setErrorMessage(null);
        name.setInvalid(false);
        name.setErrorMessage(null);
        threshold.setInvalid(false);
        threshold.setErrorMessage(null);
        discountType.setInvalid(false);
        discountType.setErrorMessage(null);
        discountValue.setInvalid(false);
        discountValue.setErrorMessage(null);
        endDate.setInvalid(false);
        endDate.setErrorMessage(null);
    }

    private static java.time.Instant toStartInstant(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    private static java.time.Instant toEndInstant(LocalDate date) {
        return date == null ? null
                : date.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant();
    }
}
