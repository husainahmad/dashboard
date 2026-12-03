package com.harmoni.menu.dashboard.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Structured response from the grounded AI agent.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiChatResponse(
        String conversationId,
        String answer,
        List<Insight> insights,
        List<Evidence> evidence,
        List<Action> actions,
        List<ToolUsage> tools,
        List<String> missingData) {

    public AiChatResponse {
        insights = insights == null ? List.of() : List.copyOf(insights);
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        actions = actions == null ? List.of() : List.copyOf(actions);
        tools = tools == null ? List.of() : List.copyOf(tools);
        missingData = missingData == null ? List.of() : List.copyOf(missingData);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Insight(String title, String description, String severity) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Evidence(String label, Object value, String unit, String tool) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Action(String label, String type, String route) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ToolUsage(String name, long durationMs, boolean ok) {
    }
}
