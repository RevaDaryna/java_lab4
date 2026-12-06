package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolTelemetryAggregator extends AbstractTelemetryAggregator implements AutoCloseable {

    private static final int DEFAULT_POOL_SIZE = 10;

    private final ExecutorService executor;

    public ThreadPoolTelemetryAggregator() {
        this(new ReplicaSimulator(), DEFAULT_POOL_SIZE);
    }

    public ThreadPoolTelemetryAggregator(ReplicaSimulator replicas, int poolSize) {
        super(replicas);
        if (poolSize <= 0) {
            throw new IllegalArgumentException("poolSize must be greater than 0");
        }
        this.executor = new ThreadPoolExecutor(poolSize, poolSize,
                0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
    }

    @Override
    protected SensorPing fetchFirstPing(SensorQuery query) {
        List<Callable<SensorPing>> tasks = ReplicaSimulator.REPLICAS.stream()
                .<Callable<SensorPing>>map(replica -> () -> replicas.ping(replica, query))
                .toList();
        try {
            return executor.invokeAny(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for replicas", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("All replicas failed", e);
        }
    }

    @Override
    public void close() {
        executor.close();
    }
}
