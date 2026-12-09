package teamchat;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

// Per-run metrics; atomic counters support updates from concurrent request threads.
public class ServerMetrics {
    private final long startMs = System.currentTimeMillis();
    private final AtomicInteger activeConnections = new AtomicInteger(0); // Counts SSE streams, not distinct users.
    private final AtomicLong totalMessages = new AtomicLong(0);
    private final AtomicLong customCount = new AtomicLong(0);
    private final AtomicLong jsonCount = new AtomicLong(0);
    private final AtomicLong wireBytes = new AtomicLong(0); // Payload bytes counted once per message; excludes headers and repeated delivery.

    public void onConnect() {
        activeConnections.incrementAndGet();
    }

    public void onDisconnect() {
        activeConnections.updateAndGet(v -> Math.max(0, v - 1));
    }

    public void onMessage(String protocol, int bytes) {
        totalMessages.incrementAndGet();
        wireBytes.addAndGet(bytes);
        if ("JSON".equalsIgnoreCase(protocol)) {
            jsonCount.incrementAndGet();
        } else {
            customCount.incrementAndGet();
        }
    }

    public String toJson(int storedCount) { // storedCount also includes history restored from earlier runs.
        long seconds = Math.max(1L, (System.currentTimeMillis() - startMs) / 1000L); // At least one second prevents division by zero.
        double rate = (double) totalMessages.get() / seconds;
        // Each counter is read separately; values may change between reads.
        return "{"
                + "\"activeConnections\":" + activeConnections.get() + ","
                + "\"totalMessages\":" + totalMessages.get() + ","
                + "\"storedMessages\":" + storedCount + ","
                + "\"customCount\":" + customCount.get() + ","
                + "\"jsonCount\":" + jsonCount.get() + ","
                + "\"wireBytes\":" + wireBytes.get() + ","
                + "\"messagesPerSec\":" + String.format(java.util.Locale.ROOT, "%.2f", rate) // Keep the JSON decimal point independent of the system locale.
                + "}";
    }
}
