package ru.ncfu.lab.ticket.llm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ru.ncfu.lab.ticket.config.LlmProperties;

class AiGatewayTest {
    private static final LlmRequest REQUEST = new LlmRequest("test", List.of("synthetic"));
    private static final LlmResponse EMPTY = new LlmResponse(List.of());
    private final LlmClient primary = mock(LlmClient.class);
    private final LlmClient fallback = mock(LlmClient.class);
    private final GatewayMetrics metrics = new GatewayMetrics();
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            2, 2, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(4));

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void retriesTemporaryFailureAndUsesFallback() throws InterruptedException {
        when(primary.generate(REQUEST)).thenThrow(new LlmFailure(LlmFailure.Kind.TRANSIENT));
        when(fallback.generate(REQUEST)).thenReturn(EMPTY);

        assertTrue(gateway(Duration.ofSeconds(1)).generate(REQUEST).fallbackUsed());

        verify(primary, times(2)).generate(REQUEST);
        verify(fallback).generate(REQUEST);
        assertTrue(metrics.snapshot().contains("primary/TRANSIENT=Attempts[count=2"));
    }

    @Test
    void doesNotRetryPermanentFailure() throws InterruptedException {
        when(primary.generate(REQUEST)).thenThrow(new LlmFailure(LlmFailure.Kind.PERMANENT));
        when(fallback.generate(REQUEST)).thenReturn(EMPTY);

        assertTrue(gateway(Duration.ofSeconds(1)).generate(REQUEST).fallbackUsed());

        verify(primary).generate(REQUEST);
        verify(fallback).generate(REQUEST);
    }

    @Test
    void cancelsSlowPrimaryAndUsesFallback() throws InterruptedException {
        AtomicBoolean interrupted = new AtomicBoolean();
        when(primary.generate(REQUEST)).thenAnswer(invocation -> {
            try {
                Thread.sleep(5000);
                return EMPTY;
            } catch (InterruptedException error) {
                interrupted.set(true);
                throw error;
            }
        });
        when(fallback.generate(REQUEST)).thenReturn(EMPTY);

        assertTrue(gateway(Duration.ofMillis(200)).generate(REQUEST).fallbackUsed());
        verify(primary, times(2)).generate(REQUEST);
        assertTrue(metrics.snapshot().contains("primary/TIMEOUT=Attempts[count=2"));
        assertTrue(interrupted.get());
    }

    @Test
    void reportsFailureWhenBothProvidersFail() throws InterruptedException {
        when(primary.generate(REQUEST)).thenThrow(new LlmFailure(LlmFailure.Kind.TRANSIENT));
        when(fallback.generate(REQUEST)).thenThrow(new LlmFailure(LlmFailure.Kind.PERMANENT));

        assertThrows(LlmFailure.class, () -> gateway(Duration.ofSeconds(1)).generate(REQUEST));
        verify(fallback).generate(REQUEST);
    }

    private AiGateway gateway(Duration timeout) {
        var properties = new LlmProperties("primary", "fallback", timeout, 2,
                LlmProperties.EmulatorMode.OK);
        return new AiGateway(Map.of("primary", primary, "fallback", fallback),
                properties, executor, metrics);
    }
}
