package com.harmoni.menu.dashboard.dto.ai;

import com.harmoni.menu.dashboard.layout.ai.AiPageContext;

/**
 * Request sent to the grounded AI agent.
 *
 * @param conversationId optional conversation to continue
 * @param message        the user's question
 * @param context        structured page context
 */
public record AiChatRequest(String conversationId, String message, AiPageContext context) {
}
