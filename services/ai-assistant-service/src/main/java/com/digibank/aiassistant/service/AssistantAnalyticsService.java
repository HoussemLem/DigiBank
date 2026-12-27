package com.digibank.aiassistant.service;

import com.digibank.aiassistant.api.AssistantInsightResponse;
import com.digibank.aiassistant.api.AssistantSnapshotRequest;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** Turns a client's banking snapshot into concise statistics and practical next steps. */
@Service
public class AssistantAnalyticsService {

    public AssistantInsightResponse analyze(AssistantSnapshotRequest snapshot) {
        String currency = snapshot.currency() == null || snapshot.currency().isBlank()
                ? "TND" : snapshot.currency().trim().toUpperCase();
        BigDecimal balance = snapshot.availableBalance();
        BigDecimal debits = snapshot.last30DayDebits();
        BigDecimal credits = snapshot.last30DayCredits();
        List<AssistantInsightResponse.Insight> insights = new ArrayList<>();

        if (snapshot.accountCount() == 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "Choose an account to get started",
                    "An account gives you a place to receive, spend, or set aside money.", "info"));
        } else if (snapshot.activeAccountCount() == 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "Review your account status",
                    "None of your accounts are currently active. Contact your bank if you need help.", "attention"));
        } else {
            insights.add(new AssistantInsightResponse.Insight(
                    "Your accounts are ready",
                    snapshot.activeAccountCount() + " of " + snapshot.accountCount()
                            + " accounts are active and available for banking.", "positive"));
        }

        if (snapshot.openLoanApplications() > 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "Loan applications in progress",
                    "You have " + snapshot.openLoanApplications()
                            + " application(s) awaiting a decision or review.", "info"));
        }
        if (snapshot.unreadNotifications() > 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "You have updates to read",
                    "There are " + snapshot.unreadNotifications()
                            + " unread banking message(s) in your inbox.", "attention"));
        }
        if (debits.signum() > 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "Recent account activity",
                    "Debits over the last 30 days total " + debits.stripTrailingZeros().toPlainString()
                            + " " + currency + ". Review your statement for the full breakdown.", "info"));
        }
        if (insights.size() == 1 && snapshot.unreadNotifications() == 0
                && snapshot.openLoanApplications() == 0 && balance.signum() > 0) {
            insights.add(new AssistantInsightResponse.Insight(
                    "A simple savings check-in",
                    "Review your balance and upcoming plans before moving money between accounts.", "positive"));
        }

        String summary = "You have " + snapshot.accountCount() + " account(s), "
                + balance.stripTrailingZeros().toPlainString() + " " + currency
                + " available. In the last 30 days, account credits totaled "
                + credits.stripTrailingZeros().toPlainString() + " " + currency + " and debits totaled "
                + debits.stripTrailingZeros().toPlainString() + " " + currency + ". You have "
                + snapshot.openLoanApplications() + " loan application(s) in progress.";
        return new AssistantInsightResponse(summary, answer(snapshot, currency), List.of(
                new AssistantInsightResponse.Statistic("Available balance", balance, currency),
                new AssistantInsightResponse.Statistic("Accounts", BigDecimal.valueOf(snapshot.accountCount()), ""),
                new AssistantInsightResponse.Statistic("Active accounts", BigDecimal.valueOf(snapshot.activeAccountCount()), ""),
                new AssistantInsightResponse.Statistic("Open loan applications", BigDecimal.valueOf(snapshot.openLoanApplications()), ""),
                new AssistantInsightResponse.Statistic("Unread messages", BigDecimal.valueOf(snapshot.unreadNotifications()), ""),
                new AssistantInsightResponse.Statistic("Credits · last 30 days", credits, currency),
                new AssistantInsightResponse.Statistic("Debits · last 30 days", debits, currency)
        ), insights);
    }

    private String answer(AssistantSnapshotRequest snapshot, String currency) {
        String question = snapshot.question() == null ? "" : snapshot.question().trim().toLowerCase();
        if (question.isBlank()) {
            return "Ask me about your available balance, accounts, recent activity, loans, or unread messages.";
        }
        if (containsAny(question, "balance", "available", "how much")) {
            return "Your available balance is " + snapshot.availableBalance().stripTrailingZeros().toPlainString()
                    + " " + currency + " across " + snapshot.accountCount() + " account(s).";
        }
        if (containsAny(question, "account", "accounts")) {
            return "You have " + snapshot.accountCount() + " account(s), and "
                    + snapshot.activeAccountCount() + " are active.";
        }
        if (containsAny(question, "spend", "spent", "debit", "outgoing")) {
            return "Your account debits over the last 30 days total "
                    + snapshot.last30DayDebits().stripTrailingZeros().toPlainString() + " " + currency + ".";
        }
        if (containsAny(question, "income", "credit", "received", "incoming")) {
            return "Your account credits over the last 30 days total "
                    + snapshot.last30DayCredits().stripTrailingZeros().toPlainString() + " " + currency + ".";
        }
        if (containsAny(question, "loan", "borrow", "application")) {
            return "You have " + snapshot.openLoanApplications() + " loan application(s) in progress. "
                    + "Open Borrowing to see their individual statuses.";
        }
        if (containsAny(question, "message", "notification", "inbox", "unread")) {
            return "You have " + snapshot.unreadNotifications() + " unread message(s). Open your inbox to read them.";
        }
        return "I can summarize your balance, accounts, 30-day activity, loan applications, and unread messages. "
                + "Try asking about one of those.";
    }

    private boolean containsAny(String value, String... terms) {
        for (String term : terms) {
            if (value.contains(term)) return true;
        }
        return false;
    }
}
