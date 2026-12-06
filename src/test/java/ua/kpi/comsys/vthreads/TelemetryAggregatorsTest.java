package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetryAggregatorsTest {

    private static final SensorQuery VALID_QUERY = new SensorQuery("DEV-IOT01", "TEMPERATURE");

    private static final Map<String, Long> B_IS_FASTEST =
            Map.of("Replica-A", 400L, "Replica-B", 20L, "Replica-C", 400L);

    @ParameterizedTest
    @ValueSource(strings = {"ThreadPool", "CompletableFuture", "VirtualThreads"})
    @Timeout(5)
    void returnsReportWithFastestPing(String type) throws Exception {
        TelemetryReport report = fetch(type, new FixedDelaySimulator(B_IS_FASTEST), VALID_QUERY);

        assertEquals("Replica-B", report.fastestPing().replicaNode());
        assertEquals(VALID_QUERY, report.query());
        assertEquals("DEV-IOT01", report.fastestPing().deviceId());
        assertTrue(report.traceId().startsWith("TRACE-IOT-"));
        assertTrue(report.totalLatencyMs() < 300,
                "should not wait for slow replicas, was " + report.totalLatencyMs() + " ms");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ThreadPool", "CompletableFuture", "VirtualThreads"})
    void rejectsInvalidQuery(String type) {
        ReplicaSimulator simulator = new ReplicaSimulator(0, 0);

        assertThrows(IllegalArgumentException.class, () -> fetch(type, simulator, null));
        assertThrows(IllegalArgumentException.class,
                () -> fetch(type, simulator, new SensorQuery("BAD", "TEMPERATURE")));
        assertThrows(IllegalArgumentException.class,
                () -> fetch(type, simulator, new SensorQuery("DEV-IOT01", "WIND")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ThreadPool", "CompletableFuture", "VirtualThreads"})
    @Timeout(5)
    void failsWhenAllReplicasFail(String type) {
        assertThrows(IllegalStateException.class, () -> fetch(type, new FailingSimulator(), VALID_QUERY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ThreadPool", "CompletableFuture", "VirtualThreads"})
    @Timeout(5)
    void generatesUniqueTraceIds(String type) throws Exception {
        ReplicaSimulator simulator = new ReplicaSimulator(0, 5);

        String first = fetch(type, simulator, VALID_QUERY).traceId();
        String second = fetch(type, simulator, VALID_QUERY).traceId();

        assertNotEquals(first, second);
    }

    @Test
    @Timeout(5)
    void virtualThreadsInterruptSlowReplicas() {
        FixedDelaySimulator simulator = new FixedDelaySimulator(B_IS_FASTEST);
        VirtualThreadTelemetryAggregator aggregator = new VirtualThreadTelemetryAggregator(simulator);

        aggregator.fetchFastestMetric(VALID_QUERY);

        assertEquals(2, simulator.cancelled.get());
    }

    @Test
    void rejectsNullSimulatorAndInvalidPoolSize() {
        assertThrows(IllegalArgumentException.class, () -> new VirtualThreadTelemetryAggregator(null));
        assertThrows(IllegalArgumentException.class,
                () -> new ThreadPoolTelemetryAggregator(new ReplicaSimulator(), 0));
    }

    private static TelemetryReport fetch(String type, ReplicaSimulator replicas, SensorQuery query) throws Exception {
        AbstractTelemetryAggregator aggregator = switch (type) {
            case "ThreadPool" -> new ThreadPoolTelemetryAggregator(replicas, 10);
            case "CompletableFuture" -> new CompletableFutureTelemetryAggregator(replicas);
            case "VirtualThreads" -> new VirtualThreadTelemetryAggregator(replicas);
            default -> throw new IllegalArgumentException("Unknown type: " + type);
        };
        try {
            return aggregator.fetchFastestMetric(query);
        } finally {
            if (aggregator instanceof AutoCloseable closeable) {
                closeable.close();
            }
        }
    }

    private static class FixedDelaySimulator extends ReplicaSimulator {

        private final Map<String, Long> delays;
        private final AtomicInteger cancelled = new AtomicInteger();

        FixedDelaySimulator(Map<String, Long> delays) {
            this.delays = delays;
        }

        @Override
        public SensorPing ping(String replicaNode, SensorQuery query) {
            try {
                Thread.sleep(delays.get(replicaNode));
            } catch (InterruptedException e) {
                cancelled.incrementAndGet();
                Thread.currentThread().interrupt();
                throw new CancellationException(replicaNode + " cancelled");
            }
            return new SensorPing(query.deviceId(), replicaNode, 20.0, Instant.now());
        }
    }

    private static class FailingSimulator extends ReplicaSimulator {

        @Override
        public SensorPing ping(String replicaNode, SensorQuery query) {
            throw new RuntimeException(replicaNode + " is down");
        }
    }
}
