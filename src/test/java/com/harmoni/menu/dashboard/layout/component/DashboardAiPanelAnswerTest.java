package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.dto.ai.AiChatResponse;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.vaadin.flow.component.Component;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DashboardAiPanelAnswerTest {

    @Test
    void answerIsRenderedAsMarkdown() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class),
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));

        ReflectionTestUtils.invokeMethod(panel, "showAnswer", new AiChatResponse(
                "conv-1", "**Total**\n- one\n- two",
                List.of(), List.of(), List.of(), List.of(), List.of()));

        Component body = findBody(panel);
        assertThat(body).isInstanceOf(MarkdownText.class);
        assertThat(body.getElement().getProperty("innerHTML", ""))
                .contains("<strong>Total</strong>", "<li>one</li>", "<li>two</li>");
    }

    @Test
    void hintsRemainPlainText() {
        DashboardAiPanel panel = new DashboardAiPanel(mock(AsyncRestClientGrowthService.class), () -> null);

        Component body = findBody(panel);

        assertThat(body).isNotInstanceOf(MarkdownText.class);
        assertThat(body.getElement().getProperty("innerHTML", "")).isEmpty();
    }

    private static Component findBody(Component component) {
        for (Component child : component.getChildren().toList()) {
            if (child.getClassNames().contains("dashboard-ai-message-text")) {
                return child;
            }
            Component nested = findBody(child);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
