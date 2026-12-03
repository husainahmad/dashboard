package com.harmoni.menu.dashboard.layout.ai;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Structured page context sent to the grounded AI agent. It is informational
 * only: the authenticated identity and RBAC scope decide what data the agent may
 * read, never this context.
 *
 * @param page                   stable page id, e.g. {@code dashboard}, {@code reports}
 * @param title                  human-readable page title
 * @param period                 date range for time-scoped pages, or {@code null}
 * @param filters                active filters such as order type, status or search
 * @param visibleMetrics         the metrics currently shown on the page
 * @param selectedEntity         the entity the user is focused on, or {@code null}
 * @param suggestedQuestions     contextual questions offered to the user
 * @param deterministicInsights  facts the dashboard computed itself, used to
 *                               ground the agent without asking it to estimate
 */
public record AiPageContext(
        String page,
        String title,
        Period period,
        Map<String, Object> filters,
        Map<String, Object> visibleMetrics,
        SelectedEntity selectedEntity,
        List<String> suggestedQuestions,
        Map<String, Object> deterministicInsights) implements Serializable {

    /**
     * Keeps existing call sites that do not have pre-computed insights.
     */
    public AiPageContext(String page, String title, Period period, Map<String, Object> filters,
                         Map<String, Object> visibleMetrics, SelectedEntity selectedEntity,
                         List<String> suggestedQuestions) {
        this(page, title, period, filters, visibleMetrics, selectedEntity, suggestedQuestions, null);
    }

    public AiPageContext {
        page = page == null || page.isBlank() ? "unknown" : page;
        title = title == null ? "" : title;
        filters = filters == null ? Map.of() : Map.copyOf(filters);
        visibleMetrics = visibleMetrics == null ? Map.of() : Map.copyOf(visibleMetrics);
        suggestedQuestions = suggestedQuestions == null ? List.of() : List.copyOf(suggestedQuestions);
        deterministicInsights = deterministicInsights == null ? Map.of() : Map.copyOf(deterministicInsights);
    }

    /**
     * A date range in ISO-8601 date form.
     */
    public record Period(String from, String to) implements Serializable {
    }

    /**
     * The entity a page is currently focused on.
     */
    public record SelectedEntity(String type, String id, String label) implements Serializable {
    }
}
