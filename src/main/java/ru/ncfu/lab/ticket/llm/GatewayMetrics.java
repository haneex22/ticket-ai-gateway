package ru.ncfu.lab.ticket.llm;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jmx.export.annotation.ManagedOperation;
import org.springframework.jmx.export.annotation.ManagedResource;
import org.springframework.stereotype.Component;

@Component
@ManagedResource(objectName = "ru.ncfu.lab.ticket:type=GatewayMetrics")
public class GatewayMetrics {
    private static final Logger LOG = LoggerFactory.getLogger(GatewayMetrics.class);
    private final Map<String, Attempts> stats = new ConcurrentHashMap<>();

    void record(String provider, String outcome, long startNanos) {
        long millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        stats.merge(provider + "/" + outcome, new Attempts(1, millis),
                (left, right) -> new Attempts(left.count + right.count,
                        left.totalMillis + right.totalMillis));
        LOG.info("llm_attempt provider={} outcome={} elapsed_ms={}", provider, outcome, millis);
    }

    @ManagedOperation
    public String snapshot() {
        return new TreeMap<>(stats).toString();
    }

    private record Attempts(long count, long totalMillis) {}
}
