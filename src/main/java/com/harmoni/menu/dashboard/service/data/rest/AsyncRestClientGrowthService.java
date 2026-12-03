package com.harmoni.menu.dashboard.service.data.rest;

import com.harmoni.menu.dashboard.configuration.GrowthProperties;
import com.harmoni.menu.dashboard.dto.ai.AiChatRequest;
import com.harmoni.menu.dashboard.dto.ai.AiChatResponse;
import org.springframework.stereotype.Service;

/**
 * Asynchronous client for the grounded AI agent. Uses the shared REST plumbing
 * so token refresh and error mapping behave like the other clients, and never
 * blocks a Vaadin request thread.
 */
@Service
public class AsyncRestClientGrowthService extends AsyncRestClientBase {

    private final String chatUrl;

    public AsyncRestClientGrowthService(TokenRefreshService tokenRefreshService, GrowthProperties properties) {
        super(tokenRefreshService);
        this.chatUrl = properties.getUrl() + "/api/v1/ai/chat";
    }

    /**
     * Asks the grounded agent a business question.
     *
     * @param request       the question and page context
     * @param callback      success callback with the structured answer
     * @param errorCallback optional error callback
     */
    public void askAsync(AiChatRequest request, AsyncRestCallback<AiChatResponse> callback,
                         AsyncRestCallback<Throwable> errorCallback) {
        makeAsyncRawPostRequest(chatUrl, request, AiChatResponse.class, callback, errorCallback);
    }

    /**
     * @return the chat endpoint derived from the configured gateway URL
     */
    String chatUrl() {
        return chatUrl;
    }
}
