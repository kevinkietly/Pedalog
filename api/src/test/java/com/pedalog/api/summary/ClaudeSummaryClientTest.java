package com.pedalog.api.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.pedalog.api.error.SummaryUnavailableException;
import com.sun.net.httpserver.HttpServer;

/**
 * Runs the real SDK against a small HTTP server on this machine that plays the Claude API. This
 * checks the request that is sent and how each kind of answer is handled, without a key or network.
 */
class ClaudeSummaryClientTest {

    private HttpServer server;
    private volatile int status = 200;
    private volatile String answer;
    private volatile String requestBody;
    private volatile String requestAuth;
    private final AtomicInteger requests = new AtomicInteger();
    /** Closed only in the timeout test, where the server must not answer before the client gives up. */
    private volatile CountDownLatch mayAnswer = new CountDownLatch(0);

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requests.incrementAndGet();
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requestAuth = exchange.getRequestHeaders().getFirst("Authorization");
            try {
                mayAnswer.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        mayAnswer.countDown();
        server.stop(0);
    }

    private ClaudeSummaryClient client(Duration timeout) {
        return new ClaudeSummaryClient(AnthropicOkHttpClient.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .apiKey("fake-key")
                .timeout(timeout)
                .maxRetries(0)
                .build(), "claude-haiku-5-5");
    }

    private String summarize() {
        return client(Duration.ofSeconds(10)).summarize("Be brief.", "Rides: 2");
    }

    private static String message(String stopReason, String contentBlocks) {
        return """
                {"id": "msg_fake", "type": "message", "role": "assistant", "model": "claude-haiku-5-5",
                 "content": [%s], "stop_reason": "%s", "stop_sequence": null,
                 "usage": {"input_tokens": 10, "output_tokens": 10}}""".formatted(contentBlocks, stopReason);
    }

    @Test
    void sendsThePromptAndReturnsOnlyTheText() {
        answer = message("end_turn", """
                {"type": "thinking", "thinking": "", "signature": "fake"},
                {"type": "text", "text": " A synthetic summary. "}""");

        assertThat(summarize()).isEqualTo("A synthetic summary.");

        assertThat(requestAuth).isEqualTo("Bearer fake-key");
        assertThat(requestBody)
                .contains("\"model\":\"claude-haiku-5-5\"")
                .contains("\"max_tokens\":1024")
                .contains("\"effort\":\"low\"")
                .contains("Be brief.")
                .contains("Rides: 2");
    }

    @Test
    void apiErrorBecomesAFriendlyFailure() {
        status = 529;
        answer = """
                {"type": "error", "error": {"type": "overloaded_error", "message": "Overloaded"}}""";

        assertThatThrownBy(this::summarize)
                .isInstanceOf(SummaryUnavailableException.class)
                .hasMessage(ClaudeSummaryClient.TRY_AGAIN);
    }

    @Test
    void rejectedKeySaysToCheckIt() {
        status = 401;
        answer = """
                {"type": "error", "error": {"type": "authentication_error", "message": "Invalid bearer token"}}""";

        assertThatThrownBy(this::summarize)
                .isInstanceOf(SummaryUnavailableException.class)
                .hasMessage(ClaudeSummaryClient.KEY_REJECTED);
    }

    @Test
    void slowAnswerTimesOut() {
        mayAnswer = new CountDownLatch(1);
        answer = message("end_turn", "{\"type\": \"text\", \"text\": \"Too late\"}");

        assertThatThrownBy(() -> client(Duration.ofMillis(300)).summarize("Be brief.", "Rides: 2"))
                .isInstanceOf(SummaryUnavailableException.class)
                .hasMessage(ClaudeSummaryClient.TRY_AGAIN);
    }

    @Test
    void refusedOrCutOffAnswersAreNotShown() {
        answer = message("refusal", "");
        assertThatThrownBy(this::summarize).isInstanceOf(SummaryUnavailableException.class);

        answer = message("max_tokens", "{\"type\": \"text\", \"text\": \"You rode\"}");
        assertThatThrownBy(this::summarize).isInstanceOf(SummaryUnavailableException.class);
    }

    @Test
    void withoutAKeyItSaysSummariesAreNotSetUp() {
        ClaudeSummaryClient noKey = new ClaudeSummaryClient("", "claude-haiku-5-5", Duration.ofSeconds(10));

        assertThatThrownBy(() -> noKey.summarize("Be brief.", "Rides: 2"))
                .isInstanceOf(SummaryUnavailableException.class)
                .hasMessage(ClaudeSummaryClient.NOT_SET_UP);
        assertThat(requests).hasValue(0);
    }
}
