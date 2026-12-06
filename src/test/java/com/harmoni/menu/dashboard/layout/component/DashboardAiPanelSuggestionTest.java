package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.dto.ai.AiChatResponse;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.harmoni.menu.dashboard.support.UiTestSupport;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class DashboardAiPanelSuggestionTest {

    @Test
    void pageSuggestionsAreHiddenAfterTheFirstQuestion() {
        DashboardAiPanel panel = panel(List.of("Why did sales drop?", "Best sellers?"));

        panel.open();
        assertThat(recommendations(panel)).hasSize(2);

        panel.openWith("Why did sales drop?");

        assertThat(recommendations(panel)).isEmpty();
    }

    @Test
    void aSecondSuggestionClickIsIgnoredWhileARequestIsInFlight() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = panel(client, List.of("First question", "Second question"));
        panel.open();

        List<Button> chips = recommendations(panel);
        assertThat(chips).hasSize(2);

        ComponentUtil.fireEvent(chips.get(0), new ClickEvent<>(chips.get(0)));
        ComponentUtil.fireEvent(chips.get(1), new ClickEvent<>(chips.get(1)));

        verify(client, times(1)).askAsync(any(), any(), any());
    }

    @Test
    void anAnswerOffersFollowUpSuggestions() {
        DashboardAiPanel panel = panel(List.of());
        AiChatResponse response = new AiChatResponse("conv-1", "Sales are down",
                List.of(new AiChatResponse.Insight("Sales drop", "Weekend dip", "warning")),
                List.of(new AiChatResponse.Evidence("Orders", 42, null, "orders")),
                List.of(), List.of(), List.of());

        ReflectionTestUtils.invokeMethod(panel, "showAnswer", response);

        assertThat(suggestions(panel).isVisible()).isTrue();
        List<String> labels = recommendations(panel).stream().map(Button::getText).toList();
        assertThat(labels)
                .contains(Messages.get("dashboard.ai.followUpInsight", "Sales drop"))
                .contains(Messages.get("dashboard.ai.followUpNext"));
    }

    private static DashboardAiPanel panel(List<String> suggestedQuestions) {
        return panel(mock(AsyncRestClientGrowthService.class), suggestedQuestions);
    }

    private static DashboardAiPanel panel(AsyncRestClientGrowthService client,
                                          List<String> suggestedQuestions) {
        return new DashboardAiPanel(client, () -> new AiPageContext("dashboard", "Dashboard",
                null, Map.of(), Map.of(), null, suggestedQuestions));
    }

    private static Div suggestions(DashboardAiPanel panel) {
        return (Div) ReflectionTestUtils.getField(panel, "suggestionsArea");
    }

    private static List<Button> recommendations(Component root) {
        return UiTestSupport.descendants(root).stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(button -> button.getClassNames().contains("dashboard-ai-suggestion"))
                .toList();
    }
}