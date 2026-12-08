package fr.lotaku.radiantisles.world;

import java.util.Arrays;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** A slow operation can be reported while its caller is still blocked. */
public final class WorldgenTrace implements AutoCloseable {
    public static final boolean DEBUG = Boolean.getBoolean("radiant_isles.debug");
    public static final Logger LOGGER = LoggerFactory.getLogger("radiant_isles/performance");
    private static final ScheduledThreadPoolExecutor WATCHDOG = watchdog();
    private static final AtomicLong SEQUENCE = new AtomicLong();
    private static final AtomicLong LAST_STACK = new AtomicLong();
    private static final AtomicLong LAST_MISSING_LOOT = new AtomicLong();
    private static final ThreadLocal<WorldgenTrace> CURRENT = new ThreadLocal<>();

    private final long id = SEQUENCE.incrementAndGet();
    private final long start = System.nanoTime();
    private final Thread owner = Thread.currentThread();
    private final WorldgenTrace parent = CURRENT.get();
    private final String operation;
    private final String detail;
    private final ScheduledFuture<?> watchdog;
    private volatile boolean closed;
    private String result = "interrupted";
    private final long[] phaseTimes = new long[Phase.values().length];
    private final int[] phaseCounts = new int[Phase.values().length];

    public enum Phase { SAVED_START, PREDICTION, CHUNK_LOAD }

    public static WorldgenTrace begin(String operation, String detail) {
        return new WorldgenTrace(operation, detail);
    }

    public static boolean reportMissingLoot() {
        long now = System.nanoTime(), previous = LAST_MISSING_LOOT.get();
        return DEBUG || (previous == 0 || now - previous > 2_000_000_000L)
                && LAST_MISSING_LOOT.compareAndSet(previous, now);
    }

    public static boolean active() { return CURRENT.get() != null; }

    public static void sample(Phase phase, long start) {
        var current = CURRENT.get();
        if (current != null) {
            current.phaseCounts[phase.ordinal()]++;
            current.phaseTimes[phase.ordinal()] += System.nanoTime() - start;
        }
    }

    private WorldgenTrace(String operation, String detail) {
        this.operation = operation;
        this.detail = detail;
        CURRENT.set(this);
        watchdog = WATCHDOG.schedule(this::stillRunning, 4, TimeUnit.SECONDS);
        if (DEBUG) LOGGER.info("{} started", description());
    }

    private static ScheduledThreadPoolExecutor watchdog() {
        var executor = new ScheduledThreadPoolExecutor(1, r -> {
            var thread = new Thread(r, "Radiant Isles diagnostics");
            thread.setDaemon(true);
            return thread;
        });
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }

    public void result(String result) { this.result = result; }

    private String description() {
        return "[" + id + (parent == null ? "" : " < " + parent.id) + "] " + operation + " (" + detail + ")";
    }

    private void stillRunning() {
        long now = System.nanoTime(), previous = LAST_STACK.get();
        if (closed || (previous != 0 && now - previous < 3_000_000_000L)
                || !LAST_STACK.compareAndSet(previous, now)) return;
        var stack = Arrays.stream(owner.getStackTrace()).limit(24).map(Object::toString)
                .collect(java.util.stream.Collectors.joining("\n    at "));
        if (!closed) LOGGER.warn("{} still running after {} ms; {} is {}\n    at {}",
                description(), (now - start) / 1_000_000, owner.getName(), owner.getState(), stack);
    }

    @Override public void close() {
        closed = true;
        watchdog.cancel(false);
        if (parent == null) CURRENT.remove(); else CURRENT.set(parent);
        long elapsed = System.nanoTime() - start;
        if (DEBUG || elapsed > 500_000_000L) {
            var phases = new StringBuilder();
            for (var phase : Phase.values()) {
                int i = phase.ordinal();
                if (phaseCounts[i] != 0) phases.append(", ").append(phase.name()).append("=")
                        .append(phaseCounts[i]).append("/").append(phaseTimes[i] / 1_000_000).append(" ms");
            }
            LOGGER.info("{}: {} in {} ms{}", description(), result, elapsed / 1_000_000, phases);
        }
    }
}
