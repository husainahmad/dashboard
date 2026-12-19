package com.harmoni.menu.dashboard.layout.menu.product;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * One selection group in the combo composition builder, as edited in the form.
 */
@Data
public class ComboGroupDraft {

    private String name;
    private boolean required;
    private int minSelect;
    private int maxSelect;
    private boolean expanded = true;
    private List<ComboComponentDraft> components = new ArrayList<>();

    public int effectiveMinSelect() {
        return required ? Math.max(1, minSelect) : Math.max(0, minSelect);
    }
}
