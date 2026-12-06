package ua.kpi.comsys.vthreads;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public abstract class AbstractTelemetryAggregator implements NetworkTelemetryAggregator {

    private static final String TRACE_PREFIX = "TRACE-IOT-";

    protected final ReplicaSimulator replicas;

    protected AbstractTelemetryAggregator(ReplicaSimulator replicas) {
        if (replicas == null) {
            throw new IllegalArgumentException("replicas cannot be null");
        }
        this.replicas = replicas;
    }

    @Override
    public final TelemetryReport fetchFastestMetric(SensorQuery query) {
        SensorQueryValidator.validate(query);

        long start = System.nanoTime();
        SensorPing fastest = fetchFirstPing(query);
        long latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        return new TelemetryReport(TRACE_PREFIX + UUID.randomUUID(), query, fastest, latencyMs);
    }

    protected abstract SensorPing fetchFirstPing(SensorQuery query);
}
