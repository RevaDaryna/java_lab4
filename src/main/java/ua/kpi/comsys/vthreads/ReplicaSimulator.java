package ua.kpi.comsys.vthreads;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ThreadLocalRandom;

public class ReplicaSimulator {

    public static final List<String> REPLICAS = List.of("Replica-A", "Replica-B", "Replica-C");

    private final long minDelayMs;
    private final long maxDelayMs;

    public ReplicaSimulator() {
        this(100, 600);
    }

    public ReplicaSimulator(long minDelayMs, long maxDelayMs) {
        if (minDelayMs < 0 || maxDelayMs < minDelayMs) {
            throw new IllegalArgumentException("Invalid delay range: " + minDelayMs + ".." + maxDelayMs);
        }
        this.minDelayMs = minDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    public SensorPing ping(String replicaNode, SensorQuery query) {
        long delay = ThreadLocalRandom.current().nextLong(minDelayMs, maxDelayMs + 1);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException(replicaNode + " request cancelled");
        }
        return new SensorPing(query.deviceId(), replicaNode, generateValue(query.metricType()), Instant.now());
    }

    private static double generateValue(String metricType) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return switch (metricType) {
            case "TEMPERATURE" -> random.nextDouble(-40, 85);
            case "HUMIDITY" -> random.nextDouble(0, 100);
            case "PRESSURE" -> random.nextDouble(900, 1100);
            case "VOLTAGE" -> random.nextDouble(3.0, 24.0);
            default -> throw new IllegalArgumentException("Unknown metricType: " + metricType);
        };
    }
}
