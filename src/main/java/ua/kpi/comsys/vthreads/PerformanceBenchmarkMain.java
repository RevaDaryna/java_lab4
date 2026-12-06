package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;

public final class PerformanceBenchmarkMain {

    private static final int DEFAULT_REQUESTS = 10_000;
    private static final int DEFAULT_WARMUP = 1_000;
    private static final SensorQuery QUERY = new SensorQuery("DEV-IOT01", "TEMPERATURE");

    private PerformanceBenchmarkMain() {
    }

    public static void main(String[] args) {
        int requests = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_REQUESTS;
        int warmup = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_WARMUP;

        System.out.printf("Benchmark: %d requests, %d warm-up requests per approach%n", requests, warmup);
        System.out.printf("Java %s, available processors: %d%n",
                Runtime.version(), Runtime.getRuntime().availableProcessors());

        List<BenchmarkResult> results = new ArrayList<>();
        try (ThreadPoolTelemetryAggregator threadPool = new ThreadPoolTelemetryAggregator()) {
            results.add(benchmark("ThreadPool (10)", threadPool, requests, warmup));
        }
        results.add(benchmark("CompletableFuture", new CompletableFutureTelemetryAggregator(), requests, warmup));
        results.add(benchmark("Virtual Threads", new VirtualThreadTelemetryAggregator(), requests, warmup));

        printReport(results);
    }

    private static BenchmarkResult benchmark(String name, NetworkTelemetryAggregator aggregator,
                                             int requests, int warmup) {
        System.out.printf("%n[%s] warm-up: %d requests...%n", name, warmup);
        runLoad(aggregator, warmup);

        System.gc();
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        threadBean.resetPeakThreadCount();
        int threadsBefore = threadBean.getThreadCount();

        System.out.printf("[%s] execution: %d requests...%n", name, requests);
        long start = System.nanoTime();
        LoadResult load = runLoad(aggregator, requests);
        double totalSeconds = (System.nanoTime() - start) / 1_000_000_000.0;

        Runtime runtime = Runtime.getRuntime();
        long heapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        int peakThreads = threadBean.getPeakThreadCount();

        long[] sorted = load.latenciesNanos().clone();
        Arrays.sort(sorted);

        BenchmarkResult result = new BenchmarkResult(
                name,
                requests,
                load.failures(),
                totalSeconds,
                requests / totalSeconds,
                percentileMs(sorted, 50),
                percentileMs(sorted, 95),
                percentileMs(sorted, 99),
                threadsBefore,
                peakThreads,
                heapMb);
        System.out.printf("[%s] done in %.2f s%n", name, totalSeconds);
        return result;
    }

    private static LoadResult runLoad(NetworkTelemetryAggregator aggregator, int requests) {
        AtomicLongArray latencies = new AtomicLongArray(requests);
        AtomicInteger failures = new AtomicInteger();

        try (ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < requests; i++) {
                int index = i;
                clients.submit(() -> {
                    long start = System.nanoTime();
                    try {
                        aggregator.fetchFastestMetric(QUERY);
                    } catch (RuntimeException e) {
                        failures.incrementAndGet();
                    }
                    latencies.set(index, System.nanoTime() - start);
                });
            }
        }

        long[] result = new long[requests];
        for (int i = 0; i < requests; i++) {
            result[i] = latencies.get(i);
        }
        return new LoadResult(result, failures.get());
    }

    private static double percentileMs(long[] sortedNanos, int percentile) {
        if (sortedNanos.length == 0) {
            return 0;
        }
        int rank = (int) Math.ceil(percentile / 100.0 * sortedNanos.length);
        int index = Math.max(0, Math.min(rank - 1, sortedNanos.length - 1));
        return sortedNanos[index] / 1_000_000.0;
    }

    private static void printReport(List<BenchmarkResult> results) {
        System.out.println();
        System.out.println("=".repeat(118));
        System.out.printf("%-18s %8s %8s %10s %12s %9s %9s %9s %10s %10s %8s%n",
                "Approach", "Requests", "Failed", "Total, s", "Throughput", "p50, ms", "p95, ms",
                "p99, ms", "Threads@0", "PeakThr", "Heap MB");
        System.out.println("-".repeat(118));
        for (BenchmarkResult r : results) {
            System.out.printf("%-18s %8d %8d %10.2f %8.1f op/s %9.1f %9.1f %9.1f %10d %10d %8d%n",
                    r.name(), r.requests(), r.failures(), r.totalSeconds(), r.throughput(),
                    r.p50Ms(), r.p95Ms(), r.p99Ms(), r.threadsBefore(), r.peakThreads(), r.heapMb());
        }
        System.out.println("=".repeat(118));
    }

    private record LoadResult(long[] latenciesNanos, int failures) {
    }

    private record BenchmarkResult(String name, int requests, int failures, double totalSeconds,
                                   double throughput, double p50Ms, double p95Ms, double p99Ms,
                                   int threadsBefore, int peakThreads, long heapMb) {
    }
}