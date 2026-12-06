package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VirtualThreadTelemetryAggregator extends AbstractTelemetryAggregator {

    public VirtualThreadTelemetryAggregator() {
        this(new ReplicaSimulator());
    }

    public VirtualThreadTelemetryAggregator(ReplicaSimulator replicas) {
        super(replicas);
    }

    @Override
    protected SensorPing fetchFirstPing(SensorQuery query) {
        List<Callable<SensorPing>> tasks = ReplicaSimulator.REPLICAS.stream()
                .<Callable<SensorPing>>map(replica -> () -> replicas.ping(replica, query))
                .toList();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            return executor.invokeAny(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for replicas", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("All replicas failed", e);
        }
    }
}
