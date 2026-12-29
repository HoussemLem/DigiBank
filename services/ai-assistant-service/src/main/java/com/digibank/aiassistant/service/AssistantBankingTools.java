package com.digibank.aiassistant.service;

import com.digibank.aiassistant.api.AssistantChatRequest.ChatContext;
import org.springframework.ai.tool.annotation.Tool;

/** Read-only views over the signed-in client's banking summary supplied with this chat turn. */
public class AssistantBankingTools {
    private final ChatContext context;

    public AssistantBankingTools(ChatContext context) {
        this.context = context;
    }

    @Tool(description = "Get the signed-in client's account count, active account count, and available balance.")
    public String getAccountOverview() {
        if (context == null) return "Account summary is not available.";
        return "Account count: " + value(context.accountCount()) + "; active accounts: "
                + value(context.activeAccountCount()) + "; available balance: "
                + value(context.availableBalance()) + " " + value(context.currency());
    }

    @Tool(description = "Get the signed-in client's total account credits and debits for the last 30 days.")
    public String getRecentActivitySummary() {
        if (context == null) return "Recent account activity is not available.";
        return "Last 30 days — debits: " + value(context.last30DayDebits()) + " " + value(context.currency())
                + "; credits: " + value(context.last30DayCredits()) + " " + value(context.currency());
    }

    @Tool(description = "Get the count of the signed-in client's loan applications currently in progress.")
    public String getLoanSummary() {
        if (context == null) return "Loan summary is not available.";
        return "Loan applications in progress: " + value(context.openLoanApplications());
    }

    @Tool(description = "Get the count of unread messages in the signed-in client's banking inbox.")
    public String getInboxSummary() {
        if (context == null) return "Inbox summary is not available.";
        return "Unread banking messages: " + value(context.unreadNotifications());
    }

    private String value(Object value) {
        return value == null ? "not available" : value.toString();
    }
}
