package com.sarab.flightagent.config;

import io.modelcontextprotocol.client.McpSyncClient;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * The MCP client(s) themselves (spring.ai.mcp.client.stdio.connections / .sse.connections
 * in application.yml) are auto-configured by spring-ai-starter-mcp-client and injected here
 * as McpSyncClient beans. This class just turns their exposed tools (search_flights,
 * get_flight_options, get_offer_details, etc.) into callbacks the model can invoke.
 *
 * NOTE: Spring AI's MCP module has moved fast across 2.0 milestones - if class names below
 * don't resolve, check org.springframework.ai:spring-ai-mcp reference docs for your exact
 * 2.0.x version before assuming this is wrong.
 */
@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient flightAgentChatClient(ChatModel chatModel,
                                             List<McpSyncClient> mcpSyncClients) {
        var toolCallbackProvider = new SyncMcpToolCallbackProvider(mcpSyncClients);

        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        You are a flight-price research assistant. You NEVER book, purchase, or
                        confirm any reservation - you only search and report. When asked to check
                        a route, call the flight search tool(s) available to you, compare options,
                        and return the single cheapest valid itinerary matching the requested dates
                        (allow +/- 1 day if the tool supports flexible-date search) as structured data.
                        If no results are found, say so explicitly rather than guessing a price.
                        """)
                .defaultToolCallbacks(toolCallbackProvider.getToolCallbacks())
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(MessageWindowChatMemory.builder().build()).build())
                .build();
    }
}
