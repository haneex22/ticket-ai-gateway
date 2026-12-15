package ru.ncfu.lab.ticket.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("llm")
public record LlmProperties(
        String activeProvider,
        String fallbackProvider,
        Duration attemptTimeout,
        int maxAttempts,
        EmulatorMode emulatorMode
) {
    public LlmProperties {
        if (attemptTimeout == null
                || attemptTimeout.compareTo(Duration.ofMillis(1)) < 0
                || attemptTimeout.compareTo(Duration.ofSeconds(2)) > 0) {
            throw new IllegalArgumentException("llm.attempt-timeout must be between 1 ms and 2 s");
        }
        if (maxAttempts < 1 || maxAttempts > 3) {
            throw new IllegalArgumentException("llm.max-attempts must be between 1 and 3");
        }
    }

    public enum EmulatorMode { OK, ERROR, TIMEOUT }
}
