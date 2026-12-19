package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.util.Messages;

/**
 * Shared labels for the combo composition builder and preview.
 */
public final class ComboFormatting {

    private ComboFormatting() {
    }

    /**
     * Human-readable selection rule, e.g. "Pick exactly 1" or "Pick 1–2".
     */
    public static String selectionRuleText(ComboGroupDraft group) {
        int min = group.effectiveMinSelect();
        int max = Math.max(0, group.getMaxSelect());
        if (min == max) {
            return Messages.get("combo.rule.exactly", min);
        }
        return Messages.get("combo.rule.range", min, max);
    }

    /**
     * Badge text for a group.
     */
    public static String requiredBadge(ComboGroupDraft group) {
        return Messages.get(group.isRequired() ? "combo.badge.required" : "combo.badge.optional");
    }

    /**
     * Extra charge label, or "Included" when nothing extra is charged.
     */
    public static String extraChargeText(double extraCharge) {
        if (extraCharge <= 0) {
            return Messages.get("combo.component.included");
        }
        return Messages.get("combo.component.extra", UiUtil.rupiah(extraCharge));
    }
}
