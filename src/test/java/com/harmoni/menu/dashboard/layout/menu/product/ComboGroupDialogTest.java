package com.harmoni.menu.dashboard.layout.menu.product;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComboGroupDialogTest {

    @Test
    void appliesEditedNameRequiredFlagAndSelectionBounds() {
        ComboGroupDraft group = ComboPricingCalculatorTest.group("Drinks", true, 1, 1,
                ComboPricingCalculatorTest.component("Tea", 0));
        ComboGroupDialog dialog = new ComboGroupDialog(group, null);

        dialog.nameField().setValue("  Drinks  ");
        dialog.requiredField().setValue(true);
        dialog.minField().setValue(1);
        dialog.maxField().setValue(2);

        assertTrue(dialog.applyChanges());
        assertEquals("Drinks", group.getName());
        assertTrue(group.isRequired());
        assertEquals(1, group.getMinSelect());
        assertEquals(2, group.getMaxSelect());
    }

    @Test
    void rejectsBlankNameAndInvalidRange() {
        ComboGroupDraft group = ComboPricingCalculatorTest.group("Sides", false, 0, 1);
        ComboGroupDialog dialog = new ComboGroupDialog(group, null);
        dialog.nameField().setValue("   ");
        assertFalse(dialog.applyChanges());

        dialog.nameField().setValue("Sides");
        dialog.minField().setValue(3);
        dialog.maxField().setValue(1);
        assertFalse(dialog.applyChanges());

        dialog.requiredField().setValue(true);
        dialog.minField().setValue(0);
        assertFalse(dialog.applyChanges(), "a required group cannot ask for zero selections");
    }
}
