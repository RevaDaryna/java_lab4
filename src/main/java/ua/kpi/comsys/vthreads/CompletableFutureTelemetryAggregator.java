package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class CompletableFutureTelemetryAggregator extends AbstractTelemetryAggregator {

    public CompletableFutureTelemetryAggregator() {
        this(new ReplicaSimulator());
    }

    public CompletableFutureTelemetryAggregator(ReplicaSimulator replicas) {
        super(replicas);
    }

    @Override
    protected SensorPing fetchFirstPing(SensorQuery query) {
        List<CompletableFuture<SensorPing>> futures = ReplicaSimulator.REPLICAS.stream()
                .map(replica -> CompletableFuture.supplyAsync(() -> replicas.ping(replica, query)))
                .toList();

        CompletableFuture<SensorPing> first = new CompletableFuture<>();
        futures.forEach(future -> future.thenAccept(first::complete));
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                .exceptionally(error -> {
                    first.completeExceptionally(error);
                    return null;
                });

        try {
            return first.join();
        } catch (CompletionException e) {
            throw new IllegalStateException("All replicas failed", e);
        } finally {
            futures.forEach(future -> future.cancel(true));
        }
    }
}
