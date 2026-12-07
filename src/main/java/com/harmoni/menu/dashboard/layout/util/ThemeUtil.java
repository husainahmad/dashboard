package com.harmoni.menu.dashboard.layout.util;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.theme.lumo.Lumo;

import java.util.function.Consumer;

/**
 * Night-first theme handling with a persisted user choice.
 *
 * The dark theme is applied synchronously on attach so the
 * default (night) renders without a flash; a saved "light"
 * preference in localStorage then corrects the mode. The
 * toggle persists every change.
 */
public final class ThemeUtil {

    private static final String STORAGE_KEY = "posharmoni-theme";
    private static final String PALETTE_STORAGE_KEY = "posharmoni-palette";
    private static final String LIGHT = "light";

    private ThemeUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Applies the dark theme synchronously and then corrects the mode from the
     * persisted localStorage preference.
     *
     * @param ui the UI to apply the theme to
     */
    public static void applySavedTheme(UI ui) {
        applySavedTheme(ui, null);
    }

    /**
     * Applies the saved theme and reports the resolved mode once known.
     *
     * @param ui            the UI to apply the theme to
     * @param onDarkApplied invoked with {@code true} when dark mode wins
     */
    public static void applySavedTheme(UI ui, Consumer<Boolean> onDarkApplied) {
        ui.getElement().getThemeList().add(Lumo.DARK);
        ui.getElement()
                .executeJs("return window.localStorage.getItem($0)", STORAGE_KEY)
                .then(String.class, saved -> ui.access(() -> {
                    boolean dark = !LIGHT.equals(saved);
                    if (dark) {
                        ui.getElement().getThemeList().add(Lumo.DARK);
                    } else {
                        ui.getElement().getThemeList().remove(Lumo.DARK);
                    }
                    if (onDarkApplied != null) {
                        onDarkApplied.accept(dark);
                    }
                    ui.getElement().executeJs(
                            "document.documentElement.style.removeProperty('background')");
                }));
    }

    /**
     * Persists the user's theme choice so it survives page reloads.
     *
     * @param ui   the UI hosting the persisted preference
     * @param dark {@code true} to remember dark mode
     */
    public static void storeTheme(UI ui, boolean dark) {
        ui.getElement().executeJs(
                "window.localStorage.setItem($0, $1)",
                STORAGE_KEY,
                dark ? "dark" : LIGHT);
    }

    /**
     * Persists the user's palette choice so the warm preset survives a reload,
     * matching how the light/dark mode is remembered.
     *
     * @param ui    the UI hosting the persisted preference
     * @param token the preset token to remember, or {@code null} for the default
     */
    public static void storePalette(UI ui, String token) {
        ui.getElement().executeJs(
                "window.localStorage.setItem($0, $1)",
                PALETTE_STORAGE_KEY,
                token == null ? "" : token);
    }

    /**
     * Applies the palette saved in localStorage, if any, by adding its
     * {@code preset-*} token to the UI theme list. Called on attach so a reload
     * keeps the chosen palette instead of snapping back to emerald.
     *
     * @param ui the UI to apply the palette to
     */
    public static void applySavedPalette(UI ui) {
        ui.getElement()
                .executeJs("return window.localStorage.getItem($0)", PALETTE_STORAGE_KEY)
                .then(String.class, saved -> ui.access(() -> {
                    if (saved == null || saved.isBlank()) {
                        return;
                    }
                    ui.getElement().getThemeList().removeIf(theme -> theme.startsWith("preset-"));
                    ui.getElement().getThemeList().add(saved);
                }));
    }
}
