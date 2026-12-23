package com.pedalog.api.summary;

import java.time.LocalDate;

/** What {@code POST /api/stats/weekly/summary} returns. The summary is never stored (spec 5.4). */
public record WeekSummaryResponse(LocalDate weekStart, LocalDate weekEnd, String summary) {
}
