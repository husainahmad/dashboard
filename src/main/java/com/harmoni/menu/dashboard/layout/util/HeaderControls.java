package com.harmoni.menu.dashboard.layout.util;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;

/**
 * Shared factories for the header controls.
 *
 * <p>The top bar used to mix {@code Button}s and {@code MenuBar}s, which gave the
 * controls different heights, paddings and hover treatments and made the row look
 * assembled rather than designed. Every control is now a {@code Button}: a plain
 * icon button for actions and a dropdown, and a {@link ContextMenu} anchored to it
 * for the menus. The shared {@code app-icon-button} class is what keeps them on one
 * grid.</p>
 */
public final class HeaderControls {

    private HeaderControls() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Creates a square icon-only header button.
     *
     * @param icon      the icon to show
     * @param ariaLabel the accessible name, also used as the tooltip
     * @return the configured button
     */
    public static Button iconButton(VaadinIcon icon, String ariaLabel) {
        Button button = new Button(new Icon(icon));
        // Tertiary, not tertiary-inline: inline collapses the button to the icon
        // height, while tertiary is the same 36px band as the labelled Ask AI
        // button, so the whole row lines up on one baseline.
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        button.addClassName("app-icon-button");
        if (ariaLabel != null && !ariaLabel.isBlank()) {
            button.setTooltipText(ariaLabel);
            button.setAriaLabel(ariaLabel);
        }
        return button;
    }

    /**
     * Attaches a click-opened dropdown menu to a header control.
     *
     * @param target the control the menu opens from
     * @return the configured context menu
     */
    public static ContextMenu menu(Button target) {
        ContextMenu menu = new ContextMenu(target);
        menu.setOpenOnClick(true);
        return menu;
    }
}
