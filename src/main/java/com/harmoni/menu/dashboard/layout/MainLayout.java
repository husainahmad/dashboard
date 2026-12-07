package com.harmoni.menu.dashboard.layout;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.harmoni.menu.dashboard.component.BroadcastMessage;
import com.harmoni.menu.dashboard.component.Broadcaster;
import com.harmoni.menu.dashboard.configuration.RbacProperties;
import com.harmoni.menu.dashboard.dto.UserDto;
import com.harmoni.menu.dashboard.event.BroadcastMessageService;
import com.harmoni.menu.dashboard.layout.ai.AiContextProvider;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.layout.component.DashboardAiPanel;
import com.harmoni.menu.dashboard.layout.component.UnsavedChangesAware;
import com.harmoni.menu.dashboard.layout.navigation.SideNavMenu;
import com.harmoni.menu.dashboard.layout.security.AccessDeniedView;
import com.harmoni.menu.dashboard.layout.security.RequiresPermission;
import com.harmoni.menu.dashboard.layout.util.HeaderControls;
import com.harmoni.menu.dashboard.layout.util.LanguageSelector;
import com.harmoni.menu.dashboard.layout.util.ThemeUtil;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.AccessService;
import com.harmoni.menu.dashboard.service.AuthorizationService;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.harmoni.menu.dashboard.util.ObjectUtil;
import com.harmoni.menu.dashboard.util.VaadinSessionUtil;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.theme.lumo.Lumo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;

/**
 * Root application shell hosting the header (logo, palette switcher, theme
 * toggle and user menu) plus the side-navigation drawer. Guards every route by
 * forwarding unauthenticated users to the login screen and surfaces broadcast
 * error notifications as toasts.
 */
@Slf4j
public class MainLayout extends AppLayout
        implements BroadcastMessageService, BeforeEnterObserver, BeforeLeaveObserver,
        AfterNavigationObserver {

    Registration broadcasterRegistration;

    /**
     * Set while the shell is re-running the navigation it already confirmed was
     * safe to abandon, so the guard does not prompt a second time.
     */
    private boolean allowNavigationOnce;

    /** Application title displayed in the header logo. */
    public static final String TITLE = "POSHarmoni";

    private final AccessService accessService;
    private final AuthorizationService authorizationService;
    private final RbacProperties rbacProperties;
    private final DashboardAiPanel dashboardAiPanel;
    private final Div contentShell = new Div();

    private final Icon moonIcon = new Icon(VaadinIcon.MOON);
    private final Icon sunIcon = new Icon(VaadinIcon.SUN_O);
    private Button themeToggle;

    /**
     * Creates the app shell, building the header and drawer navigation.
     *
     * @param accessService resolves the logged-in user for the header menu
     */
    public MainLayout(AccessService accessService, AuthorizationService authorizationService,
                      RbacProperties rbacProperties, AsyncRestClientGrowthService growthClient) {
        this.accessService = accessService;
        this.authorizationService = authorizationService;
        this.rbacProperties = rbacProperties;
        this.dashboardAiPanel = new DashboardAiPanel(growthClient, this::currentAiContext);
        contentShell.addClassName("dashboard-ai-shell");
        contentShell.setSizeFull();
        super.setContent(contentShell);
        setPrimarySection(Section.DRAWER);
        createHeader();
        createDrawer();
        dashboardAiPanel.attachTo(this);
    }

    /**
     * Creates the header with a drawer toggle, logo, palette switcher, theme
     * toggle and user menu.
     */
    private void createHeader() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setTooltipText(Messages.get("nav.toggle"));

        H2 logo = createLogo();

        HorizontalLayout actions = new HorizontalLayout(createDashboardAiButton(), createPaletteMenu(),
                LanguageSelector.create(), createThemeToggle(), createUserMenu());
        actions.setSpacing(true);
        actions.setPadding(false);
        actions.setAlignItems(FlexComponent.Alignment.CENTER);

        HorizontalLayout navbar = new HorizontalLayout(toggle, logo, actions);
        navbar.setWidthFull();
        navbar.setPadding(false);
        navbar.setSpacing(false);
        navbar.setAlignItems(FlexComponent.Alignment.CENTER);
        navbar.setFlexGrow(1, logo);
        navbar.addClassName("app-navbar");

        addToNavbar(navbar);
    }

    /**
     * Creates the logo with a badge and title.
     *
     * @return the logo component
     */
    private H2 createLogo() {
        Div badge = new Div("P");
        badge.addClassName("app-logo-icon");
        H2 logo = new H2(badge, new Span(TITLE));
        logo.addClassName("app-logo");
        return logo;
    }

    /**
     * Creates the global toolbar button that opens the right-side assistant
     * drawer.
     *
     * @return the assistant button
     */
    private Button createDashboardAiButton() {
        Button button = new Button(Messages.get("dashboard.ai.button"),
                VaadinIcon.SPARK_LINE.create(), event -> dashboardAiPanel.toggle());
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        button.addClassName("app-ai-button");
        button.addClassName("app-header-control");
        dashboardAiPanel.setReturnFocusTarget(button);
        return button;
    }

    private AiPageContext currentAiContext() {
        Component content = getContent();
        if (content instanceof AiContextProvider provider) {
            return provider.aiPageContext();
        }
        String title = pageTitle(content);
        return new AiPageContext("unknown", title, null, null, null, null, null);
    }

    private static String pageTitle(Component content) {
        if (content == null) {
            return Messages.get("dashboard.ai.unknownPage");
        }
        PageTitle pageTitle = content.getClass().getAnnotation(PageTitle.class);
        if (pageTitle == null || pageTitle.value().isBlank()) {
            return content.getClass().getSimpleName();
        }
        String title = pageTitle.value();
        int separator = title.indexOf('|');
        return separator > 0 ? title.substring(0, separator).trim() : title.trim();
    }

    /**
     * Creates the palette menu with options to switch between the default and
     * warm color palettes.
     *
     * @return the palette menu component
     */
    private Button createPaletteMenu() {
        Button button = HeaderControls.iconButton(VaadinIcon.PALETTE, Messages.get("nav.palette"));
        ContextMenu menu = HeaderControls.menu(button);
        menu.addItem(Messages.get("nav.palette.emerald"), event -> applyPalette(null));
        menu.addItem(Messages.get("nav.palette.warm"), event -> applyPalette("preset-warm"));
        return button;
    }

    /**
     * Applies the selected palette by removing any existing preset and adding
     * the new one. If the token is null, it reverts to the default palette.
     *
     * @param token the theme token to apply, or null for default
     */
    private void applyPalette(String token) {
        UI.getCurrent().getElement().getThemeList().removeIf(theme -> theme.startsWith("preset-"));
        if (token != null) {
            UI.getCurrent().getElement().getThemeList().add(token);
        }
        ThemeUtil.storePalette(UI.getCurrent(), token);
    }

    /**
     * Creates the theme toggle button that switches between light and dark
     * modes. The initial state is determined by the current theme.
     *
     * @return the theme toggle button
     */
    private Button createThemeToggle() {
        // App boots in night mode, so the toggle offers light first.
        Button toggle = new Button(sunIcon);
        toggle.addClassName("app-icon-button");
        toggle.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        toggle.setTooltipText(Messages.get("nav.themeToggle"));
        toggle.setAriaLabel(Messages.get("nav.themeToggle"));
        toggle.addClickListener(event -> {
            boolean dark = UI.getCurrent().getElement().getThemeList().contains(Lumo.DARK);
            if (dark) {
                UI.getCurrent().getElement().getThemeList().remove(Lumo.DARK);
                toggle.setIcon(moonIcon);
                ThemeUtil.storeTheme(UI.getCurrent(), false);
            } else {
                UI.getCurrent().getElement().getThemeList().add(Lumo.DARK);
                toggle.setIcon(sunIcon);
                ThemeUtil.storeTheme(UI.getCurrent(), true);
            }
        });
        themeToggle = toggle;
        return toggle;
    }

    /**
     * Creates the user menu with the user's initials and name. If no user is
     * logged in, it shows "Guest". The menu provides a sign-out option.
     *
     * @return the user menu component
     */
    private Component createUserMenu() {
        UserDto user = accessService.getUserDetail();
        String name = user != null && ObjectUtils.isNotEmpty(user.getUsername())
                ? user.getUsername() : Messages.get("label.guest");
        String initials = name.length() >= 2 ? name.substring(0, 2).toUpperCase() : name.toUpperCase();

        Div avatar = new Div(initials);
        avatar.addClassName("app-avatar");
        Span label = new Span(name);
        label.addClassName("app-user-name");
        HorizontalLayout chip = new HorizontalLayout(avatar, label);
        chip.addClassName("app-user-chip");
        chip.setAlignItems(FlexComponent.Alignment.CENTER);

        Button userButton = new Button(chip);
        userButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        userButton.addClassName("app-user-button");
        userButton.setAriaLabel(Messages.get("nav.userMenu"));

        ContextMenu menu = HeaderControls.menu(userButton);
        menu.addItem(Messages.get("action.signOut"), event -> logout());
        return userButton;
    }

    /**
     * Logs out the user by closing the current session and navigating to the
     * login view.
     */
    private void logout() {
        getUI().ifPresent(ui -> ui.getSession().close());
        getUI().ifPresent(ui -> ui.navigate(LoginView.class));
    }

    /**
     * Creates the side navigation drawer with the main menu items.
     */
    private void createDrawer() {
        addToDrawer(new SideNavMenu(authorizationService, rbacProperties));
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        if (content == null) {
            contentShell.removeAll();
            contentShell.add(dashboardAiPanel);
            return;
        }
        Component component = content.getElement().getComponent().orElseThrow(
                () -> new IllegalArgumentException("Content must be a Component"));
        component.getElement().setAttribute("content", "");
        contentShell.removeAll();
        contentShell.add(component, dashboardAiPanel);
    }

    @Override
    public Component getContent() {
        return contentShell.getChildren()
                .filter(component -> component.getElement().hasAttribute("content"))
                .findFirst()
                .orElse(null);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        DashboardAiPanel.register(attachEvent.getUI(), dashboardAiPanel);
        ThemeUtil.applySavedTheme(attachEvent.getUI(),
                dark -> themeToggle.setIcon(dark ? sunIcon : moonIcon));
        ThemeUtil.applySavedPalette(attachEvent.getUI());
        broadcasterRegistration = Broadcaster.register(this::acceptNotification);
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        broadcasterRegistration.remove();
        broadcasterRegistration = null;
    }

    /**
     * Accepts a broadcast message and routes it: validation failures stay a
     * short toast, unauthorized responses return to login. Server failures are
     * reported by the caller that made the request, so they are not surfaced
     * again here.
     *
     * @param message the broadcast message as a JSON string
     */
    private void acceptNotification(String message) {
        try {
            BroadcastMessage broadcastMessage = (BroadcastMessage) ObjectUtil.jsonStringToBroadcastMessageClass(message);
            if (ObjectUtils.isNotEmpty(broadcastMessage) && ObjectUtils.isNotEmpty(broadcastMessage.getType())) {
                handleBroadcastError(broadcastMessage);
            }
        } catch (JsonProcessingException e) {
            log.warn("Could not parse broadcast message", e);
        }
    }

    /**
     * Routes a failed request by severity. Validation failures stay a short
     * toast; unauthorized responses still return to login.
     *
     * @param broadcastMessage the broadcast message to process
     */
    private void handleBroadcastError(BroadcastMessage broadcastMessage) {
        if (BroadcastMessage.BAD_REQUEST_FAILED.equals(broadcastMessage.getType())) {
            access(() -> UiUtil.error(Messages.get("error.toast.badRequest")));
            return;
        }
        if (BroadcastMessage.FORBIDDEN.equals(broadcastMessage.getType())) {
            access(() -> UiUtil.error(Messages.get("error.toast.forbidden")));
            return;
        }
        if (BroadcastMessage.UN_AUTHORIZED.equals(broadcastMessage.getType())) {
            getUI().ifPresent(ui -> ui.access(() -> {
                VaadinSessionUtil.close();
                ui.navigate(LoginView.class);
            }));
        }
    }

    private void access(Runnable action) {
        getUI().ifPresent(ui -> ui.access(action::run));
    }

    /**
     * Forwards to the login screen when no JWT token is present in the session.
     *
     * @param beforeEnterEvent the navigation event carrying the target route
     */
    @Override
    public void afterNavigation(AfterNavigationEvent afterNavigationEvent) {
        dashboardAiPanel.onPageContextChanged(currentAiContext());
    }

    @Override
    public void beforeEnter(BeforeEnterEvent beforeEnterEvent) {
        String token = VaadinSessionUtil.getAttribute(VaadinSessionUtil.JWT_TOKEN, String.class);
        if (ObjectUtils.isEmpty(token)) {
            beforeEnterEvent.forwardTo(LoginView.class);
            return;
        }
        Class<?> target = beforeEnterEvent.getNavigationTarget();
        RequiresPermission required = target.getAnnotation(RequiresPermission.class);
        if (required != null && !authorizationService.hasAnyPermission(required.value())) {
            beforeEnterEvent.forwardTo(AccessDeniedView.class);
        }
    }

    /**
     * Warns before a navigation throws away unsaved editor state.
     *
     * <p>Editor forms register their dirty state through
     * {@link UnsavedChangesAware}; this walks the routed content and, when any of
     * it reports unsaved changes, postpones navigation and asks the operator to
     * discard. Confirming resumes the same navigation once, which prevents the
     * guard from re-prompting on the second pass.</p>
     *
     * @param event the pending navigation
     */
    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (allowNavigationOnce) {
            allowNavigationOnce = false;
            return;
        }
        Class<?> target = event.getNavigationTarget();
        // Logout closes the session first, and the access-denied page has no state
        // worth protecting, so neither should raise the prompt.
        if (target == LoginView.class || target == AccessDeniedView.class) {
            return;
        }
        Component content = getContent();
        if (content == null || !containsUnsavedChanges(content)) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction action = event.postpone();
        UiUtil.confirmDiscard(Messages.get("dialog.unsaved.leaveText"), () -> {
            allowNavigationOnce = true;
            action.proceed();
        });
    }

    private static boolean containsUnsavedChanges(Component component) {
        if (component instanceof UnsavedChangesAware aware && aware.hasUnsavedChanges()) {
            return true;
        }
        return component.getChildren().anyMatch(MainLayout::containsUnsavedChanges);
    }
}