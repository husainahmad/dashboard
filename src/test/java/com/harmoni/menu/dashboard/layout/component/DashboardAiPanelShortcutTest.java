package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.internal.nodefeature.ElementListenerMap;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DashboardAiPanelShortcutTest {

    @Test
    void questionKeepsKeystrokesAwayFromGlobalListShortcuts() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class),
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));

        TextArea question = (TextArea) findQuestion(panel);
        assertThat(question).isNotNull();
        var expressions = question.getElement().getNode().getFeature(ElementListenerMap.class)
                .getExpressions("keydown");
        assertThat(expressions)
                .anyMatch(expression -> expression.contains("event.stopPropagation()"))
                .anyMatch(expression -> expression.contains("event.ctrlKey"))
                .anyMatch(expression -> expression.contains("event.key"));
    }

    private static Component findQuestion(Component component) {
        for (Component child : component.getChildren().toList()) {
            if (child.getClassNames().contains("dashboard-ai-question")) {
                return child;
            }
            Component nested = findQuestion(child);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
