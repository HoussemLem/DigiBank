package com.digibank.aiassistant.api;

import java.math.BigDecimal;
import java.util.List;

public record AssistantInsightResponse(
        String summary,
        String answer,
        List<Statistic> statistics,
        List<Insight> insights
) {
    public record Statistic(String label, BigDecimal value, String unit) { }
    public record Insight(String title, String detail, String tone) { }
}
