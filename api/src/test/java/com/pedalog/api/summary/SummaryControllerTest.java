package com.pedalog.api.summary;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.pedalog.api.error.SummaryUnavailableException;

/** Web-layer tests for {@code POST /api/stats/weekly/summary} (spec 5.4). The service is a mock. */
@WebMvcTest(SummaryController.class)
class SummaryControllerTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SummaryService summaryService;

    @Test
    void returnsTheSummaryAsJson() throws Exception {
        when(summaryService.summarizeWeek(MONDAY))
                .thenReturn(new WeekSummaryResponse(MONDAY, SUNDAY, "A synthetic summary."));

        mockMvc.perform(post("/api/stats/weekly/summary").param("weekStart", "2026-12-14"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.weekStart").value("2026-12-14"))
                .andExpect(jsonPath("$.weekEnd").value("2026-12-20"))
                .andExpect(jsonPath("$.summary").value("A synthetic summary."));
    }

    @Test
    void unavailableSummaryReturns503WithAFriendlyMessage() throws Exception {
        when(summaryService.summarizeWeek(MONDAY))
                .thenThrow(new SummaryUnavailableException("Please try again.", new RuntimeException("secret detail")));

        mockMvc.perform(post("/api/stats/weekly/summary").param("weekStart", "2026-12-14"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Summary unavailable"))
                .andExpect(jsonPath("$.detail").value("Please try again."));
    }

    @Test
    void missingOrMalformedWeekStartReturns400() throws Exception {
        mockMvc.perform(post("/api/stats/weekly/summary"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mockMvc.perform(post("/api/stats/weekly/summary").param("weekStart", "14/12/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(summaryService);
    }
}
