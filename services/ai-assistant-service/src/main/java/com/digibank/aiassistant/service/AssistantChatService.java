package com.digibank.aiassistant.service;

import com.digibank.aiassistant.api.AssistantChatRequest;
import java.util.List;
import java.util.Locale;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssistantChatService {
    private static final String SYSTEM_PROMPT = """
            You are DigiBank's friendly in-app banking assistant. Reply in the language the client uses.
            Use the read-only DigiBank tools for client-specific facts. If a fact is absent, say you cannot
            see it and point the client to the relevant DigiBank page. Never invent
            balances, transactions, approvals, policies, or account details. You can explain how to use the
            website and summarize the provided figures, but you cannot move money, create or change accounts,
            approve requests, or give investment, tax, or legal advice. For sensitive account actions, direct
            the client to the relevant secure page. Keep answers clear and concise.
            """;

    private final ObjectProvider<ChatClient.Builder> chatClientBuilder;

    public AssistantChatService(ObjectProvider<ChatClient.Builder> chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
    }

    public String reply(AssistantChatRequest request) {
        ChatClient.Builder builder = chatClientBuilder.getIfAvailable();
        if (builder == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Gemini is unavailable. Check GEMINI_API_KEY and the configured model.");
        }

        List<Message> history = request.history() == null ? List.of() : request.history().stream()
                .filter(turn -> turn.role() != null && turn.content() != null)
                .filter(turn -> turn.role().equalsIgnoreCase("user") || turn.role().equalsIgnoreCase("assistant"))
                .map(turn -> turn.role().toLowerCase(Locale.ROOT).equals("assistant")
                        ? (Message) new AssistantMessage(turn.content()) : new UserMessage(turn.content()))
                .toList();

        try {
            return builder.build().prompt()
                    .system(SYSTEM_PROMPT)
                    .messages(history)
                    .tools(new AssistantBankingTools(request.context()))
                    .user(request.message().trim())
                    .call()
                    .content();
        } catch (RuntimeException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, explain(failure));
        }
    }

    private String explain(Throwable failure) {
        StringBuilder details = new StringBuilder();
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null) details.append(' ').append(cause.getMessage().toLowerCase(Locale.ROOT));
        }
        String text = details.toString();
        if (text.contains("429") || text.contains("resource_exhausted") || text.contains("quota")) {
            return "Gemini's free-tier quota or rate limit was reached. Check the Gemini API rate limits for this project and retry after it resets.";
        }
        if (text.contains("401") || text.contains("403") || text.contains("api key not valid")
                || text.contains("permission_denied") || text.contains("invalid api key")) {
            return "Gemini rejected the key or this project is not allowed to use the selected model. Check GEMINI_API_KEY and the model's access in AI Studio.";
        }
        if (text.contains("404") || text.contains("not_found") || text.contains("unknown model")) {
            return "The configured Gemini model was not found. Check GEMINI_MODEL and confirm that the model is available to this project.";
        }
        return "Gemini could not answer this request. Check the ai-assistant-service console for the provider error, then retry.";
    }
}
