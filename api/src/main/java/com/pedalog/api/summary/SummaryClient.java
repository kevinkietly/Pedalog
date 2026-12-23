package com.pedalog.api.summary;

/**
 * Sends one prompt to a language model and returns the text it writes. An interface, so tests can
 * mock it and never call the real API.
 */
public interface SummaryClient {

    /**
     * @param instructions how to write the summary (the system prompt)
     * @param week the week's stats and ride notes
     * @throws com.pedalog.api.error.SummaryUnavailableException if there is no summary to return
     */
    String summarize(String instructions, String week);
}
