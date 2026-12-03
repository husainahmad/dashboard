package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DashboardAiPanelContextTest {

    @Test
    void pageChangeStartsANewConversation() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class),
                () -> context("dashboard", "Dashboard"));
        ReflectionTestUtils.setField(panel, "conversationId", "conv-1");

        panel.onPageContextChanged(context("promotions", "Promotions"));

        assertThat(ReflectionTestUtils.getField(panel, "conversationId")).isNull();
    }

    @Test
    void samePageKeepsTheConversation() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class),
                () -> context("dashboard", "Dashboard"));
        panel.onPageContextChanged(context("dashboard", "Dashboard"));
        ReflectionTestUtils.setField(panel, "conversationId", "conv-1");

        panel.onPageContextChanged(context("dashboard", "Dashboard"));

        assertThat(ReflectionTestUtils.getField(panel, "conversationId")).isEqualTo("conv-1");
    }

    @Test
    void navigationChangesTheContextLabel() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class),
                () -> context("dashboard", "Dashboard"));

        panel.onPageContextChanged(context("categories", "Category"));

        assertThat(contextLabel(panel).getText())
                .isEqualTo(Messages.get("dashboard.ai.context", "Category"));
    }

    @Test
    void missingContextFallsBackToUnknownPage() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class), () -> null);

        panel.onPageContextChanged(null);

        assertThat(contextLabel(panel).getText())
                .isEqualTo(Messages.get("dashboard.ai.context", Messages.get("dashboard.ai.unknownPage")));
    }

    private static AiPageContext context(String page, String title) {
        return new AiPageContext(page, title, null, Map.of(), Map.of(), null, List.of());
    }

    private static Span contextLabel(Component component) {
        for (Component child : component.getChildren().toList()) {
            if (child instanceof Span span && span.getClassNames().contains("dashboard-ai-context")) {
                return span;
            }
            Span nested = contextLabel(child);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
