package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.dto.ai.AiChatRequest;
import com.harmoni.menu.dashboard.dto.ai.AiChatResponse;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Right-side assistant drawer opened from the application toolbar. It asks the
 * grounded AI agent about the page currently rendered by using the structured
 * page context, then renders the answer with its insights, evidence and safe
 * navigation actions.
 */
@Slf4j
public class DashboardAiPanel extends VerticalLayout {

    private static final String MESSAGE_CLASS = "dashboard-ai-message";

    private static final Set<String> ALLOWED_ROUTES =
            Set.of("/", "/report", "/product", "/promotion", "/category", "/customers");

    private final AsyncRestClientGrowthService client;
    private final Supplier<AiPageContext> contextSupplier;
    private final TextArea question = new TextArea(Messages.get("dashboard.ai.question"));
    private final VerticalLayout transcript = new VerticalLayout();
    private final Div statusArea = new Div();
    private final Div starterSuggestions = new Div();
    private final Div suggestionsArea = new Div();
    private final Button askButton = new Button(Messages.get("dashboard.ai.ask"), VaadinIcon.PAPERPLANE.create());
    private final Span contextLabel = new Span();
    private final AtomicInteger requestToken = new AtomicInteger();

    private AppLayout host;
    private Component returnFocusTarget;
    private AiPageContext currentContext;
    private String conversationId;
    private String lastAsked;
    private boolean askInFlight;

    public DashboardAiPanel(AsyncRestClientGrowthService client, Supplier<AiPageContext> contextSupplier) {
        this.client = client;
        this.contextSupplier = contextSupplier;
        this.currentContext = contextOrFallback(null);

        addClassName("dashboard-ai-panel");
        setPadding(true);
        setSpacing(true);
        setSizeFull();
        getElement().setAttribute("role", "complementary");

        H2 title = new H2(Messages.get("dashboard.ai.title"));
        title.addClassName("dashboard-ai-panel-title");

        contextLabel.addClassName("dashboard-ai-context");

        Button newChatButton = new Button(VaadinIcon.PLUS.create(), event -> newConversation());
        newChatButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON);
        newChatButton.setAriaLabel(Messages.get("dashboard.ai.newChat"));
        newChatButton.setTooltipText(Messages.get("dashboard.ai.newChat"));
        newChatButton.addClassName("dashboard-ai-new-chat");

        Button closeButton = new Button(VaadinIcon.CLOSE_SMALL.create(), event -> close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ICON);
        closeButton.setAriaLabel(Messages.get(Messages.Keys.ACTION_CLOSE));
        closeButton.addClassName("dashboard-ai-panel-close");

        HorizontalLayout header = new HorizontalLayout(title, contextLabel, newChatButton, closeButton);
        header.addClassName("dashboard-ai-panel-header");
        header.setWidthFull();
        header.setPadding(false);
        header.setSpacing(true);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setFlexGrow(1, title);

        question.setWidthFull();
        question.setMinHeight("4.5rem");
        question.setMaxLength(2000);
        question.addClassName("dashboard-ai-question");
        question.getElement()
                .addEventListener("keydown", event -> {
                    if (!askButton.isEnabled()) {
                        return;
                    }
                    String key = event.getEventData().getString("event.key");
                    boolean modifier = event.getEventData().getBoolean("event.ctrlKey")
                            || event.getEventData().getBoolean("event.metaKey");
                    if (modifier && "Enter".equals(key)) {
                        ask();
                    }
                })
                .addEventData("event.key")
                .addEventData("event.ctrlKey")
                .addEventData("event.metaKey")
                .stopPropagation();

        transcript.addClassName("dashboard-ai-answer");
        transcript.getElement().setAttribute("aria-live", "polite");
        transcript.setPadding(false);
        transcript.setSpacing(true);
        transcript.setWidthFull();

        statusArea.addClassName("dashboard-ai-status");
        starterSuggestions.addClassNames("dashboard-ai-suggestions", "dashboard-ai-starters");
        starterSuggestions.getElement().setAttribute("role", "group");
        starterSuggestions.getElement().setAttribute("aria-label",
                Messages.get("dashboard.ai.suggestionsAria"));
        suggestionsArea.addClassName("dashboard-ai-suggestions");
        suggestionsArea.getElement().setAttribute("role", "group");
        suggestionsArea.getElement().setAttribute("aria-label",
                Messages.get("dashboard.ai.suggestionsAria"));

        updateContextLabel();
        showHint();
        refreshSuggestions();

        askButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        askButton.addClickListener(event -> ask());

        HorizontalLayout actions = new HorizontalLayout(askButton);
        actions.addClassName("dashboard-ai-panel-actions");
        actions.setWidthFull();
        actions.setPadding(false);
        actions.setSpacing(false);
        actions.setJustifyContentMode(FlexComponent.JustifyContentMode.END);

        add(header, transcript, suggestionsArea, question, actions);
        setFlexGrow(1, transcript);
    }

    public void attachTo(AppLayout hostLayout) {
        this.host = hostLayout;
    }

    /**
     * Sets the control that opened the drawer so focus can return to it when the
     * drawer closes.
     *
     * @param target the control to focus on close, or {@code null}
     */
    public void setReturnFocusTarget(Component target) {
        this.returnFocusTarget = target;
    }

    /**
     * Makes this panel reachable from the views rendered inside the same UI, so
     * contextual "Explain with AI" buttons can open it with a pre-filled
     * question.
     *
     * @param ui    the UI the panel belongs to
     * @param panel the panel to register
     */
    public static void register(UI ui, DashboardAiPanel panel) {
        if (ui != null && panel != null) {
            ComponentUtil.setData(ui, DashboardAiPanel.class, panel);
        }
    }

    /**
     * Opens the assistant for the source component's page and asks the given
     * question. Does nothing when the panel is not registered for the UI.
     *
     * @param source   the component the user acted on
     * @param question the question to pre-fill and ask
     */
    public static void requestExplain(Component source, String question) {
        if (source == null) {
            return;
        }
        source.getUI().ifPresent(ui -> {
            DashboardAiPanel panel = ComponentUtil.getData(ui, DashboardAiPanel.class);
            if (panel != null) {
                panel.openWith(question);
            }
        });
    }

    public void open() {
        applyContext(contextOrFallback(contextSupplier.get()));

        if (host != null) {
            host.getElement().setAttribute("ai-drawer-open", "");
        }
        question.focus();
    }

    /**
     * Opens the drawer and immediately asks the given question using the current
     * page context.
     *
     * @param prefillQuestion the question to ask, ignored when blank
     */
    public void openWith(String prefillQuestion) {
        open();
        if (prefillQuestion != null && !prefillQuestion.isBlank()) {
            question.setValue(prefillQuestion);
            ask();
        }
    }

    public void close() {
        requestToken.incrementAndGet();
        askInFlight = false;
        askButton.setEnabled(true);
        clearStatus();
        if (host != null) {
            host.getElement().removeAttribute("ai-drawer-open");
        }
        if (returnFocusTarget instanceof Focusable focusable && returnFocusTarget.isAttached()) {
            focusable.focus();
        }
    }

    public void toggle() {
        if (isOpen()) {
            close();
        } else {
            open();
        }
    }

    public boolean isOpen() {
        return host != null && host.getElement().hasAttribute("ai-drawer-open");
    }

    public void onPageContextChanged(AiPageContext context) {
        applyContext(contextOrFallback(context));
    }

    /**
     * Starts a fresh conversation: clears the transcript, the stored
     * conversation id and the input, and re-shows the page hint.
     */
    public void newConversation() {
        requestToken.incrementAndGet();
        askInFlight = false;
        askButton.setEnabled(true);
        conversationId = null;
        lastAsked = null;
        transcript.removeAll();
        clearStatus();
        question.clear();
        question.setInvalid(false);
        showHint();
        refreshSuggestions();
    }

    private void applyContext(AiPageContext next) {
        if (!next.page().equals(currentContext.page())) {
            requestToken.incrementAndGet();
            askInFlight = false;
            askButton.setEnabled(true);
            conversationId = null;
            lastAsked = null;
            transcript.removeAll();
            clearStatus();
        }
        currentContext = next;
        updateContextLabel();
        if (messageCount() == 0) {
            showHint();
            refreshSuggestions();
        }
    }

    /**
     * Counts rendered conversation messages, ignoring the transient status
     * message (hint, loading or error) that shares the transcript.
     *
     * @return the number of user and assistant messages in the transcript
     */
    private int messageCount() {
        return (int) transcript.getChildren()
                .filter(component -> component != statusArea && component != starterSuggestions)
                .count();
    }

    private void refreshSuggestions() {
        if (messageCount() > 0) {
            clearStarterSuggestions();
            return;
        }
        renderSuggestions(currentContext.suggestedQuestions(),
                "dashboard.ai.suggestionsTitle", starterSuggestions);
        transcript.remove(starterSuggestions);
        if (starterSuggestions.isVisible()) {
            transcript.add(starterSuggestions);
        }
    }

    private void showFollowUpSuggestions(AiChatResponse response) {
        List<String> prompts = new ArrayList<>();
        for (AiChatResponse.Insight insight : response.insights()) {
            if (insight != null && insight.title() != null && !insight.title().isBlank()) {
                prompts.add(Messages.get("dashboard.ai.followUpInsight", insight.title()));
            }
            if (prompts.size() == 2) {
                break;
            }
        }
        if (!response.evidence().isEmpty()) {
            prompts.add(Messages.get("dashboard.ai.followUpEvidence"));
        }
        prompts.add(Messages.get("dashboard.ai.followUpNext"));
        prompts.add(Messages.get("dashboard.ai.followUpDeeper"));
        renderSuggestions(prompts, "dashboard.ai.followUpsTitle", suggestionsArea);
    }

    private void renderSuggestions(List<String> prompts, String titleKey, Div target) {
        target.removeAll();
        List<String> distinct = prompts.stream()
                .filter(prompt -> prompt != null && !prompt.isBlank())
                .distinct()
                .limit(3)
                .toList();
        if (distinct.isEmpty()) {
            target.setVisible(false);
            return;
        }

        Span heading = new Span(Messages.get(titleKey));
        heading.addClassName("dashboard-ai-suggestions-title");
        target.add(heading);

        for (String prompt : distinct) {
            Button chip = new Button(prompt, VaadinIcon.SPARK_LINE.create(), event -> {
                if (askInFlight) {
                    return;
                }
                question.setValue(prompt);
                question.focus();
                ask();
            });
            chip.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
            chip.addClassName("dashboard-ai-suggestion");
            chip.setWidthFull();
            chip.setTooltipText(prompt);
            target.add(chip);
        }
        target.setVisible(true);
    }

    private void hideSuggestions() {
        suggestionsArea.removeAll();
        suggestionsArea.setVisible(false);
    }

    private void clearStarterSuggestions() {
        starterSuggestions.removeAll();
        starterSuggestions.setVisible(false);
        transcript.remove(starterSuggestions);
    }

    private void ask() {
        if (askInFlight) {
            return;
        }
        String message = question.getValue() == null ? "" : question.getValue().trim();
        if (message.isBlank()) {
            question.setInvalid(true);
            question.setErrorMessage(Messages.get("dashboard.ai.required"));
            return;
        }
        question.setInvalid(false);

        AiPageContext context = contextOrFallback(contextSupplier.get());
        currentContext = context;
        updateContextLabel();
        lastAsked = message;
        appendMessage(new Span(message), "dashboard-ai-message--user");
        question.clear();
        clearStarterSuggestions();
        hideSuggestions();

        UI ui = getUI().orElse(null);
        int token = requestToken.incrementAndGet();
        askInFlight = true;
        askButton.setEnabled(false);
        showLoading();

        client.askAsync(new AiChatRequest(conversationId, message, context),
                response -> UiUtil.safeAccess(ui, () -> {
                    if (token != requestToken.get()) {
                        return;
                    }
                    askInFlight = false;
                    askButton.setEnabled(true);
                    showAnswer(response);
                }),
                error -> UiUtil.safeAccess(ui, () -> {
                    if (token != requestToken.get()) {
                        return;
                    }
                    askInFlight = false;
                    askButton.setEnabled(true);
                    showError(error);
                }));
    }

    private void showHint() {
        if (messageCount() > 0) {
            return;
        }
        setStatus(new Span(Messages.get("dashboard.ai.hintForPage", currentContext.title())),
                "dashboard-ai-message--hint");
    }

    private void showLoading() {
        setStatus(new Span(Messages.get("dashboard.ai.thinkingForPage", currentContext.title())),
                "dashboard-ai-message--loading");
    }

    private void clearStatus() {
        statusArea.removeAll();
        transcript.remove(statusArea);
    }

    private void setStatus(Component body, String modifier) {
        statusArea.removeAll();
        Div message = new Div();
        message.addClassName(MESSAGE_CLASS);
        message.addClassName(modifier);
        body.addClassName("dashboard-ai-message-text");
        message.add(body);
        statusArea.add(message);
        transcript.remove(statusArea);
        transcript.add(statusArea);
        scrollToBottom();
    }

    private void appendMessage(Component body, String modifier) {
        Div message = new Div();
        message.addClassName(MESSAGE_CLASS);
        message.addClassName(modifier);
        body.addClassName("dashboard-ai-message-text");
        message.add(body);
        transcript.add(message);
        scrollToBottom();
    }

    private void scrollToBottom() {
        getUI().ifPresent(ui -> transcript.getElement()
                .executeJs("this.scrollTop = this.scrollHeight"));
    }

    private void updateContextLabel() {
        contextLabel.setText(Messages.get("dashboard.ai.context", currentContext.title()));
        question.setPlaceholder(Messages.get("dashboard.ai.placeholderForPage", currentContext.title()));
    }

    private static AiPageContext contextOrFallback(AiPageContext context) {
        if (context != null) {
            return context;
        }
        return new AiPageContext("unknown", Messages.get("dashboard.ai.unknownPage"),
                null, null, null, null, null);
    }

    private void showAnswer(AiChatResponse response) {
        clearStatus();
        if (response == null) {
            appendMessage(new Span(Messages.get("dashboard.ai.empty")), "dashboard-ai-message--error");
            return;
        }
        if (response.conversationId() != null && !response.conversationId().isBlank()) {
            this.conversationId = response.conversationId();
        }

        boolean structured = !response.insights().isEmpty() || !response.evidence().isEmpty()
                || !response.actions().isEmpty() || !response.missingData().isEmpty();
        if (!structured) {
            appendMessage(answerBody(response.answer()), "dashboard-ai-message--answer");
            showFollowUpSuggestions(response);
            return;
        }

        VerticalLayout content = new VerticalLayout();
        content.setPadding(false);
        content.setSpacing(true);
        content.add(answerBody(response.answer()));

        if (!response.insights().isEmpty()) {
            VerticalLayout insights = new VerticalLayout();
            insights.setPadding(false);
            insights.setSpacing(false);
            for (AiChatResponse.Insight insight : response.insights()) {
                Span title = new Span(insight.title() == null ? "" : insight.title());
                title.addClassName("promo-name");
                Span description = new Span(insight.description() == null ? "" : insight.description());
                description.addClassName("promo-meta");
                VerticalLayout item = new VerticalLayout(title, description);
                item.setPadding(false);
                item.setSpacing(false);
                insights.add(item);
            }
            content.add(insights);
        }

        if (!response.evidence().isEmpty()) {
            VerticalLayout evidence = new VerticalLayout();
            evidence.setPadding(false);
            evidence.setSpacing(false);
            for (AiChatResponse.Evidence item : response.evidence()) {
                Span label = new Span(item.label() == null ? "" : item.label());
                label.addClassName("metric-label");
                Span value = new Span(formatEvidence(item));
                value.addClassName("metric-value");
                HorizontalLayout row = new HorizontalLayout(label, value);
                row.setWidthFull();
                row.setSpacing(true);
                row.setPadding(false);
                row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
                evidence.add(row);
            }
            content.add(evidence);
        }

        if (!response.actions().isEmpty()) {
            HorizontalLayout actions = new HorizontalLayout();
            actions.addClassName("dashboard-ai-answer-actions");
            actions.setSpacing(true);
            actions.setPadding(false);
            for (AiChatResponse.Action action : response.actions()) {
                if (!ALLOWED_ROUTES.contains(action.route())) {
                    continue;
                }
                Button button = new Button(action.label(), event -> navigate(action.route()));
                button.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY_INLINE);
                actions.add(button);
            }
            if (actions.getComponentCount() > 0) {
                content.add(actions);
            }
        }

        if (!response.missingData().isEmpty()) {
            Span missing = new Span(String.join(" ", response.missingData()));
            missing.addClassName("dashboard-ai-error-detail");
            content.add(missing);
        }

        appendMessage(content, "dashboard-ai-message--answer");
        showFollowUpSuggestions(response);
    }

    private Component answerBody(String text) {
        String answer = text == null || text.isBlank() ? Messages.get("dashboard.ai.empty") : text;
        try {
            return new MarkdownText(answer);
        } catch (LinkageError | RuntimeException error) {
            log.warn("Could not render the AI answer as markdown; showing plain text", error);
            return new Span(answer);
        }
    }

    private static String formatEvidence(AiChatResponse.Evidence evidence) {
        String value = evidence.value() == null ? "" : String.valueOf(evidence.value());
        String unit = evidence.unit() == null ? "" : evidence.unit();
        return (value + " " + unit).trim();
    }

    private void navigate(String route) {
        getUI().ifPresent(ui -> ui.navigate(route));
    }

    private void showError(Throwable error) {
        log.warn("Could not get a dashboard AI answer", error);
        clearStatus();
        if (isConversationAccessError(error)) {
            conversationId = null;
        }

        Span title = new Span(Messages.get("dashboard.ai.errorTitle"));
        title.addClassName("dashboard-ai-error-title");
        Span detail = new Span(errorMessage(error));
        detail.addClassName("dashboard-ai-error-detail");

        Button retry = new Button(Messages.get("dashboard.ai.retry"), event -> {
            if (lastAsked != null) {
                question.setValue(lastAsked);
            }
            ask();
        });
        retry.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY_INLINE);
        retry.addClassName("dashboard-ai-retry");

        setStatus(new Div(title, detail, retry), "dashboard-ai-message--error");
    }

    private static String errorMessage(Throwable error) {
        Throwable cause = rootCause(error);
        if (cause instanceof WebClientResponseException response) {
            int status = response.getStatusCode().value();
            if (status == 401 || status == 403) {
                return Messages.get("dashboard.ai.errorAuth");
            }
            if (status >= 500) {
                return Messages.get("dashboard.ai.errorUnavailable");
            }
        }
        if (cause instanceof WebClientRequestException) {
            return Messages.get("dashboard.ai.errorUnavailable");
        }
        return Messages.get("dashboard.ai.error");
    }

    private static boolean isConversationAccessError(Throwable error) {
        Throwable cause = rootCause(error);
        return cause instanceof WebClientResponseException response
                && (response.getStatusCode().value() == 403
                || response.getStatusCode().value() == 404);
    }

    private static Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }
}
