package com.harmoni.menu.dashboard.layout.component;

import com.harmoni.menu.dashboard.dto.ai.AiChatRequest;
import com.harmoni.menu.dashboard.layout.ai.AiPageContext;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientGrowthService;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DashboardAiPanelExplainTest {

    @Test
    void openWithPrefillsTheQuestionAndAsks() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = new DashboardAiPanel(client,
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));

        panel.openWith("What changed today?");

        ArgumentCaptor<AiChatRequest> request = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(client).askAsync(request.capture(), any(), any());
        assertThat(request.getValue().message()).isEqualTo("What changed today?");
        assertThat(request.getValue().context().page()).isEqualTo("dashboard");
        assertThat(userMessageText(panel)).isEqualTo("What changed today?");
        assertThat(question(panel).getValue()).isBlank();
    }

    @Test
    void openWithBlankLeavesTheQuestionEmptyAndDoesNotAsk() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = new DashboardAiPanel(client,
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));

        panel.openWith("  ");

        verify(client, org.mockito.Mockito.never()).askAsync(any(), any(), any());
        assertThat(question(panel).getValue()).isBlank();
    }

    @Test
    void suggestionsComeFromThePageContextAndAskWhenClicked() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = new DashboardAiPanel(client,
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of("Why did sales drop?", "Best sellers?")));
        panel.open();

        List<Button> chips = findByClass(panel, Button.class, "dashboard-ai-suggestion");
        assertThat(chips).extracting(Button::getText)
                .containsExactly("Why did sales drop?", "Best sellers?");

        ComponentUtil.fireEvent(chips.get(0), new ClickEvent<>(chips.get(0)));

        ArgumentCaptor<AiChatRequest> request = ArgumentCaptor.forClass(AiChatRequest.class);
        verify(client).askAsync(request.capture(), any(), any());
        assertThat(request.getValue().message()).isEqualTo("Why did sales drop?");
    }

    @Test
    void newConversationClearsTheTranscriptAndConversationId() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = new DashboardAiPanel(client,
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));
        ReflectionTestUtils.setField(panel, "conversationId", "conv-1");

        panel.openWith("What changed today?");

        VerticalLayout transcript = (VerticalLayout) ReflectionTestUtils.getField(panel, "transcript");
        assertThat(countByClass(transcript, "dashboard-ai-message--user")).isEqualTo(1);

        panel.newConversation();

        assertThat(countByClass(transcript, "dashboard-ai-message--user")).isZero();
        assertThat(countByClass(transcript, "dashboard-ai-message--answer")).isZero();
        assertThat(ReflectionTestUtils.getField(panel, "conversationId")).isNull();
    }

    @Test
    void closeAndNewConversationReEnableAskWhileRequestInFlight() {
        AsyncRestClientGrowthService client = mock(AsyncRestClientGrowthService.class);
        DashboardAiPanel panel = new DashboardAiPanel(client,
                () -> new AiPageContext("dashboard", "Dashboard", null,
                        Map.of(), Map.of(), null, List.of()));
        Button ask = (Button) ReflectionTestUtils.getField(panel, "askButton");

        panel.openWith("What changed today?");
        assertThat(ask.isEnabled()).isFalse();

        panel.close();
        assertThat(ask.isEnabled()).isTrue();

        panel.openWith("What changed today?");
        assertThat(ask.isEnabled()).isFalse();

        panel.newConversation();
        assertThat(ask.isEnabled()).isTrue();
    }

    private static long countByClass(Component root, String className) {
        long count = root.getClassNames().contains(className) ? 1 : 0;
        for (Component child : root.getChildren().toList()) {
            count += countByClass(child, className);
        }
        return count;
    }

    private static <T extends Component> List<T> findByClass(Component root, Class<T> type, String className) {
        List<T> found = new ArrayList<>();
        collect(root, type, className, found);
        return found;
    }

    private static <T extends Component> void collect(Component root, Class<T> type, String className, List<T> found) {
        for (Component child : root.getChildren().toList()) {
            if (type.isInstance(child) && child.getClassNames().contains(className)) {
                found.add(type.cast(child));
            }
            collect(child, type, className, found);
        }
    }

    private static TextArea question(Component component) {
        for (Component child : component.getChildren().toList()) {
            if (child instanceof TextArea area && area.getClassNames().contains("dashboard-ai-question")) {
                return area;
            }
            TextArea nested = question(child);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private static String userMessageText(Component component) {
        for (Component child : component.getChildren().toList()) {
            if (child.getClassNames().contains("dashboard-ai-message--user")) {
                for (Component body : child.getChildren().toList()) {
                    if (body.getClassNames().contains("dashboard-ai-message-text")) {
                        return body.getElement().getText();
                    }
                }
            }
            String nested = userMessageText(child);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }
}
