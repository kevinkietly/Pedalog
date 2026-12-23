package com.pedalog.api.summary;

import java.time.Duration;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.pedalog.api.error.SummaryUnavailableException;

/** Calls the Claude API with the official Java SDK. The only class that knows about Anthropic. */
@Component
public class ClaudeSummaryClient implements SummaryClient {

    static final String NOT_SET_UP =
            "Summaries are not set up. Set ANTHROPIC_API_KEY for the API and restart it.";
    static final String KEY_REJECTED =
            "Claude did not accept the API key. Check ANTHROPIC_API_KEY for the API and restart it.";
    static final String TRY_AGAIN = "Claude could not summarize this week right now. Please try again in a minute.";

    /** Covers the model's thinking as well as the paragraph itself, so it is higher than the text needs. */
    private static final long MAX_TOKENS = 1024;

    private static final Logger log = LoggerFactory.getLogger(ClaudeSummaryClient.class);

    /** Null when there is no API key. */
    private final AnthropicClient client;
    private final String model;

    @Autowired
    public ClaudeSummaryClient(
            @Value("${pedalog.summary.api-key}") String apiKey,
            @Value("${pedalog.summary.model}") String model,
            @Value("${pedalog.summary.timeout}") Duration timeout) {
        this(apiKey.isBlank() ? null : AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .timeout(timeout)
                .maxRetries(1)
                .build(), model);
    }

    /** For tests, which point the SDK at a local fake server. */
    ClaudeSummaryClient(AnthropicClient client, String model) {
        this.client = client;
        this.model = model;
    }

    @Override
    public String summarize(String instructions, String week) {
        if (client == null) {
            throw new SummaryUnavailableException(NOT_SET_UP);
        }

        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(MAX_TOKENS)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .system(instructions)
                .addUserMessage(week)
                .build();

        Message message;
        try {
            message = client.messages().create(params);
        } catch (UnauthorizedException ex) {
            log.warn("Claude API rejected the key: {}", ex.toString());
            throw new SummaryUnavailableException(KEY_REJECTED, ex);
        } catch (AnthropicException ex) {
            // Everything else: no credit left, rate limits, timeouts and network errors.
            log.warn("Claude API call failed: {}", ex.toString());
            throw new SummaryUnavailableException(TRY_AGAIN, ex);
        }

        // Anything but a normal end is a refusal or a text cut off halfway, so don't show it.
        boolean finished = message.stopReason().filter(StopReason.END_TURN::equals).isPresent();
        // The answer can start with a thinking block, so pick the text blocks by type.
        String text = message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining())
                .strip();
        if (!finished || text.isEmpty()) {
            log.warn("Claude API returned no usable summary (stop reason {})", message.stopReason());
            throw new SummaryUnavailableException(TRY_AGAIN);
        }
        return text;
    }
}
