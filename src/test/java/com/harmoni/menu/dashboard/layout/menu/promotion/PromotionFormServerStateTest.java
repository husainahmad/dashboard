package com.harmoni.menu.dashboard.layout.menu.promotion;

import com.harmoni.menu.dashboard.dto.PromotionDto;
import com.harmoni.menu.dashboard.dto.PromotionRuleDto;
import com.harmoni.menu.dashboard.layout.enums.PromotionRuleType;
import com.harmoni.menu.dashboard.layout.enums.PromotionStatus;
import com.harmoni.menu.dashboard.layout.enums.PromotionType;
import com.harmoni.menu.dashboard.layout.organization.FormAction;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the mapping between the menu service's promotion payload and the two
 * dashboard-only fields the editor shows.
 *
 * <p>The menu returns the discount as a {@code PERCENTAGE}/{@code FIXED_AMOUNT} rule
 * and the on/off state as {@code status}; it has no {@code discountValue} or
 * {@code active} field. Reading the detail straight into the form therefore used to
 * leave the discount blank and the Active checkbox unticked, and saving only wrote
 * those ignored fields, so an edited discount never reached the engine.</p>
 */
class PromotionFormServerStateTest {

    @Test
    void editingAnActivePromotion_showsItsSavedDiscountAndTicksActive() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT, promotion(PromotionStatus.ACTIVE));

        assertTrue(equalsAmount("10", form.getDiscountValueField().getValue()),
                "the saved percentage rule has to populate the discount field");
        assertEquals(Boolean.TRUE, form.getActiveCheckbox().getValue(),
                "an ACTIVE promotion has to show the checkbox ticked");
    }

    @Test
    void editingAPausedPromotion_leavesActiveUnticked() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT, promotion(PromotionStatus.PAUSED));

        assertFalse(Boolean.TRUE.equals(form.getActiveCheckbox().getValue()),
                "only an ACTIVE promotion is active; PAUSED is not");
    }

    @Test
    void editingTheDiscount_submitsTheNewValueAndKeepsTheCapRule() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT, promotion(PromotionStatus.ACTIVE));
        form.getDiscountValueField().setValue(new BigDecimal("15.5"));

        List<PromotionRuleDto> rules = form.buildAggregate().getRules();

        assertEquals(2, rules.size(), "the old discount rule is replaced, not appended");
        assertTrue(rules.stream().anyMatch(rule -> rule.getRuleType() == PromotionRuleType.PERCENTAGE
                        && equalsAmount("15.5", rule.getDiscountValue())),
                "the amount the operator typed has to reach the menu service as a rule");
        assertTrue(rules.stream().anyMatch(rule -> rule.getRuleType() == PromotionRuleType.MAX_DISCOUNT_AMOUNT
                        && equalsAmount("50", rule.getMaxDiscountAmount())),
                "a cap the form does not edit must survive the update");
    }

    @Test
    void creatingAPercentagePromotion_submitsADiscountRule() throws Exception {
        PromotionForm form = newForm(FormAction.CREATE, null);
        form.getNameField().setValue("Lunch");
        form.getCodeField().setValue("LUNCH");
        form.getTypeSelect().setValue(PromotionType.PERCENTAGE);
        form.getDiscountValueField().setValue(new BigDecimal("12"));

        List<PromotionRuleDto> rules = form.buildAggregate().getRules();

        assertTrue(rules.stream().anyMatch(rule -> rule.getRuleType() == PromotionRuleType.PERCENTAGE
                        && equalsAmount("12", rule.getDiscountValue())),
                "a new promotion needs a rule or the engine has nothing to price from");
    }

    private static PromotionDto promotion(PromotionStatus status) {
        return PromotionDto.builder()
                .id(7L)
                .name("Lunch special")
                .code("LUNCH")
                .promotionType(PromotionType.PERCENTAGE)
                .status(status)
                .priority(1)
                .rules(new ArrayList<>(List.of(
                        PromotionRuleDto.builder()
                                .ruleType(PromotionRuleType.PERCENTAGE)
                                .discountValue(new BigDecimal("10"))
                                .build(),
                        PromotionRuleDto.builder()
                                .ruleType(PromotionRuleType.MAX_DISCOUNT_AMOUNT)
                                .maxDiscountAmount(new BigDecimal("50"))
                                .build())))
                .build();
    }

    private static boolean equalsAmount(String expected, BigDecimal actual) {
        return actual != null && actual.compareTo(new BigDecimal(expected)) == 0;
    }

    private static PromotionForm newForm(FormAction formAction, PromotionDto promotion) throws Exception {
        PromotionForm form = new PromotionForm(null, null, null, null,
                PromotionEditorContext.builder().formAction(formAction).promotionDto(promotion).build());
        invoke(form, "configureFields");
        invoke(form, "configureSpecialPriceGrid");
        invoke(form, "addValidation");
        invoke(form, "addFields");
        invoke(form, "restoreBean");
        return form;
    }

    private static void invoke(PromotionForm form, String name) throws Exception {
        Method method = PromotionForm.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(form);
    }
}
