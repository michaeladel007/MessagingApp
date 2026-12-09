package teamchat; // Keep this class in the same package as the other project classes.

import java.util.concurrent.atomic.AtomicInteger; // Thread-safe int counter for updates from multiple threads.
import java.util.concurrent.atomic.AtomicLong; // Thread-safe long counters for larger totals.

// Collects server statistics and formats them as JSON for monitoring.
// Counters reset for each server run; this class does not save them to disk.
// Each Atomic operation safely updates one counter without synchronized here.
public class ServerMetrics {
    private final long startMs = System.currentTimeMillis(); // Object creation time in milliseconds; used to calculate elapsed runtime.
    // private limits access to this class. final fixes the counter reference, but its value can still change.
    private final AtomicInteger activeConnections = new AtomicInteger(0); // Number of open SSE connections, which can differ from the number of distinct users.
    private final AtomicLong totalMessages = new AtomicLong(0); // New messages accepted during the current server run.
    private final AtomicLong customCount = new AtomicLong(0); // Accepted messages using the CUSTOM protocol.
    private final AtomicLong jsonCount = new AtomicLong(0); // Accepted messages using the JSON protocol.
    private final AtomicLong wireBytes = new AtomicLong(0); // Encoded payload bytes counted once per new message; excludes headers and repeated delivery to recipients.

    public void onConnect() { // Called when the server adds a new SSE connection.
        activeConnections.incrementAndGet(); // Atomically add one; the returned updated value is not needed here.
    }

    public void onDisconnect() { // Called when the server removes an active SSE connection.
        activeConnections.updateAndGet(v -> Math.max(0, v - 1)); // Atomically subtract one and clamp the result to zero; v is the current count.
    }

    public void onMessage(String protocol, int bytes) { // Called once after a new message is saved; bytes is its encoded UTF-8 payload size.
        totalMessages.incrementAndGet(); // Count the new message; replaying history does not call this method.
        wireBytes.addAndGet(bytes); // Add this payload size once; this does not measure all network traffic.
        if ("JSON".equalsIgnoreCase(protocol)) { // Ignore letter case; calling on the constant also handles a null protocol safely.
            jsonCount.incrementAndGet(); // Count this message as JSON.
        } else { // Other values count as CUSTOM; the server validates the protocol before calling this method.
            customCount.incrementAndGet(); // Count this message as CUSTOM.
        }
    }

    public String toJson(int storedCount) { // storedCount comes from ChatRepository and may include messages from earlier server runs.
        long seconds = Math.max(1L, (System.currentTimeMillis() - startMs) / 1000L); // Elapsed whole seconds, with a minimum of one to prevent division by zero.
        double rate = (double) totalMessages.get() / seconds; // Average messages per second since startup; the double cast avoids integer division.
        // Each get() reads one counter safely, but all fields are not read as one atomic snapshot.
        return "{" // Start the JSON object; this method returns a String and does not send it over the network.
                + "\"activeConnections\":" + activeConnections.get() + "," // Current number of active SSE connections.
                + "\"totalMessages\":" + totalMessages.get() + "," // Messages accepted during the current server run.
                + "\"storedMessages\":" + storedCount + "," // All messages currently in the repository, including restored history.
                + "\"customCount\":" + customCount.get() + "," // CUSTOM messages counted during this run.
                + "\"jsonCount\":" + jsonCount.get() + "," // JSON messages counted during this run.
                + "\"wireBytes\":" + wireBytes.get() + "," // Total encoded payload bytes for newly accepted messages.
                + "\"messagesPerSec\":" + String.format(java.util.Locale.ROOT, "%.2f", rate) // Two decimal places; Locale.ROOT uses a decimal point so the result remains valid JSON.
                + "}"; // Close the JSON object; the server uses it for /metrics and SSE metrics events.
    }
}
