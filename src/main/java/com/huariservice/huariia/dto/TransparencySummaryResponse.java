package com.huariservice.huariia.dto;

import java.math.BigDecimal;

/**
 * Aggregated platform-level transparency summary consumed by citizen and admin dashboards.
 */
public record TransparencySummaryResponse(
        long totalParliamentarians,
        long deputiesCount,
        long senatorsCount,
        long totalBillsCount,
        long totalExpensesCount,
        BigDecimal totalExpensesAmount
) {
}
