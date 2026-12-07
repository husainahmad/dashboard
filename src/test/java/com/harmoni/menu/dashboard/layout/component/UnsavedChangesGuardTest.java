package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.layout.menu.promotion.PromotionEditorContext;
import com.harmoni.menu.dashboard.layout.menu.promotion.PromotionForm;
import com.harmoni.menu.dashboard.layout.organization.FormAction;
import com.harmoni.menu.dashboard.dto.PromotionDto;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shell asks routed content whether it holds unsaved edits before letting a
 * navigation discard them. These pin the two states a freshly opened editor must
 * report, so the guard does not prompt when there is nothing to lose.
 */
class UnsavedChangesGuardTest {

    @Test
    void freshlyOpenedPromotionHasNothingToDiscard() throws Exception {
        PromotionForm form = newPromotionForm();

        assertFalse(form.hasUnsavedChanges(),
                "opening an editor must not itself look like an unsaved change");
    }

    @Test
    void editingAPromotionFieldCountsAsUnsaved() throws Exception {
        PromotionForm form = newPromotionForm();

        form.getNameField().setValue("Weekend Special");

        assertTrue(form.hasUnsavedChanges(),
                "a typed field the binder tracks has to raise the guard");
    }

    private static PromotionForm newPromotionForm() throws Exception {
        PromotionDto promotion = new PromotionDto();
        promotion.setId(1L);
        PromotionForm form = new PromotionForm(null, null, null, null,
                PromotionEditorContext.builder().formAction(FormAction.EDIT).promotionDto(promotion).build());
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
