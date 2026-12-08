package fr.lotaku.radiantisles.world;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.LoggerFactory;

public final class StructureMetrics {
    private static final long WARNING = 500_000_000L;
    private static final AtomicLong lastWarning = new AtomicLong();
    private final LongAdder accepted = new LongAdder();
    private final LongAdder vanilla = new LongAdder();
    private final LongAdder unsupported = new LongAdder();
    private final LongAdder exposed = new LongAdder();
    private final LongAdder empty = new LongAdder();
    private final LongAdder overlaps = new LongAdder();
    private final LongAdder emptyChunks = new LongAdder();
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, LongAdder>> byType = new ConcurrentHashMap<>();

    void recordEmptyChunk() { emptyChunks.increment(); }

    void record(String type, String reason) {
        if (WorldgenTrace.DEBUG) byType.computeIfAbsent(type, ignored -> new ConcurrentHashMap<>())
                .computeIfAbsent(reason == null ? "accepted" : reason, ignored -> new LongAdder()).increment();
        if (reason == null) accepted.increment();
        else switch (reason) {
            case "vanilla", "biome" -> vanilla.increment();
            case "buried" -> exposed.increment();
            case "void" -> empty.increment();
            case "overlap" -> overlaps.increment();
            default -> unsupported.increment();
        }
    }

    public String byType() {
        var result = new StringBuilder("Structure starts by type (generation attempts):");
        new java.util.TreeMap<>(byType).forEach((type, counts) -> {
            long total = counts.values().stream().mapToLong(LongAdder::sum).sum();
            var good = counts.get("accepted");
            long accepted = good == null ? 0 : good.sum();
            result.append("\n").append(type).append(": candidates=").append(total)
                    .append(" accepted=").append(accepted).append(" rejected=").append(total - accepted);
            new java.util.TreeMap<>(counts).forEach((reason, count) -> {
                if (!reason.equals("accepted")) result.append(" ").append(reason).append("=").append(count.sum());
            });
        });
        return result.toString();
    }

    String summary() {
        long a = accepted.sum(), b = vanilla.sum(), c = unsupported.sum(), d = exposed.sum(), e = empty.sum(), f = overlaps.sum();
        return "Structure starts: candidates=%d accepted=%d; rejected vanilla=%d support=%d exposed underground=%d void=%d overlap=%d; empty chunks skipped=%d"
                .formatted(a+b+c+d+e+f, a, b, c, d, e, f, emptyChunks.sum());
    }

    public static void slow(String stage, String detail, long elapsed) { slow(stage, detail, elapsed, false); }

    public static void slow(String stage, String detail, long elapsed, boolean debug) {
        if (elapsed < WARNING) {
            if (debug) LoggerFactory.getLogger("radiant_isles/performance").info("{} ({}): {} ms", stage, detail, elapsed / 1_000_000);
            return;
        }
        long now = System.nanoTime(), previous = lastWarning.get();
        if (debug || (previous == 0 || now - previous >= 5_000_000_000L)
                && lastWarning.compareAndSet(previous, now)) {
            LoggerFactory.getLogger("radiant_isles/performance").warn("{} ({}): {} ms", stage, detail, elapsed / 1_000_000);
        }
    }
}
