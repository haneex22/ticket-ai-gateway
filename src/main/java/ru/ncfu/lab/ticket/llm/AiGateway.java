package ru.ncfu.lab.ticket.llm;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.stereotype.Component;
import ru.ncfu.lab.ticket.config.LlmProperties;

@Component
public class AiGateway {
    private final Map<String, LlmClient> providers;
    private final LlmProperties properties;
    private final ThreadPoolExecutor executor;
    private final GatewayMetrics metrics;

    public AiGateway(Map<String, LlmClient> clients, LlmProperties properties,
                     ThreadPoolExecutor executor, GatewayMetrics metrics) {
        providers = Map.copyOf(clients);
        if (!providers.containsKey(properties.activeProvider())
                || !providers.containsKey(properties.fallbackProvider())
                || properties.activeProvider().equals(properties.fallbackProvider())) {
            throw new IllegalArgumentException("Configure two distinct LLM providers");
        }
        this.properties = properties;
        this.executor = executor;
        this.metrics = metrics;
    }

    public Result generate(LlmRequest request) {
        for (int attempt = 1; attempt <= properties.maxAttempts(); attempt++) {
            try {
                return new Result(attempt(properties.activeProvider(), request), false);
            } catch (LlmFailure failure) {
                if (failure.kind() == LlmFailure.Kind.INTERRUPTED) {
                    throw failure;
                }
                if (!failure.retryable()) {
                    break;
                }
            }
        }
        return new Result(attempt(properties.fallbackProvider(), request), true);
    }

    private LlmResponse attempt(String provider, LlmRequest request) {
        long start = System.nanoTime();
        try {
            LlmResponse response = withinTimeout(providers.get(provider), request);
            if (response == null) {
                throw new LlmFailure(LlmFailure.Kind.PERMANENT);
            }
            metrics.record(provider, "OK", start);
            return response;
        } catch (LlmFailure failure) {
            metrics.record(provider, failure.kind().name(), start);
            throw failure;
        }
    }

    private LlmResponse withinTimeout(LlmClient client, LlmRequest request) {
        Future<LlmResponse> future;
        try {
            future = executor.submit(() -> client.generate(request));
        } catch (RejectedExecutionException error) {
            throw new LlmFailure(LlmFailure.Kind.OVERLOADED);
        }
        try {
            return future.get(properties.attemptTimeout().toNanos(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException error) {
            future.cancel(true);
            executor.purge();
            throw new LlmFailure(LlmFailure.Kind.TIMEOUT);
        } catch (InterruptedException error) {
            future.cancel(true);
            executor.purge();
            Thread.currentThread().interrupt();
            throw new LlmFailure(LlmFailure.Kind.INTERRUPTED);
        } catch (ExecutionException error) {
            if (error.getCause() instanceof LlmFailure failure) {
                throw failure;
            }
            throw new LlmFailure(LlmFailure.Kind.PERMANENT);
        }
    }

    public record Result(LlmResponse response, boolean fallbackUsed) {}
}
