package teamchat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

public class ChatWebServer {
    private static final int MAX_REQUEST_BYTES = 64 * 1024;

    // Represents a single client connected via Server-Sent Events (SSE).
    private static final class SseClient {
        final OutputStream out;
        final String username;
        final String room;
        SseClient(OutputStream out, String username, String room) {
            this.out = out; this.username = username; this.room = room;
        }
        // so that multiple threads don't write to the same OutputStream at the same time
        synchronized void send(String event, String data) throws IOException {
            out.write(("event: " + event + "\ndata: " + data + "\n\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private final int port;
    private final ChatRepository store;
    private final ServerMetrics metrics = new ServerMetrics();
    private final List<SseClient> clients = new CopyOnWriteArrayList<>();

    public ChatWebServer(int port) throws IOException {
        this.port = port;
        this.store = new ChatRepository();
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newCachedThreadPool()); // to handle multiple users at the same time use multiple threads 
        server.createContext("/", this::handlePage); // createContex("/path" , handleMethod) used as a routing table when user presses this pass HTTPExchange to handler method
        server.createContext("/register", this::handleRegister);
        server.createContext("/login", this::handleLogin);
        server.createContext("/groups", this::handleGroups);
        server.createContext("/groups/members", this::handleGroupMembers);
        server.createContext("/groups/members/add", this::handleAddGroupMember);
        server.createContext("/groups/members/remove", this::handleRemoveGroupMember);
        server.createContext("/groups/join", this::handlePrivateGroupEndpoint);
        server.createContext("/groups/available", this::handleAvailableGroups);
        server.createContext("/users", this::handleUsers);
        server.createContext("/presence", this::handlePresence);
        server.createContext("/events", this::handleEvents);
        server.createContext("/send", this::handleSend);
        server.createContext("/metrics", this::handleMetrics);
        server.start();
        System.out.println("Server running at http://localhost:" + port);
        System.out.println("LAN URL for phones: http://" + getLocalIp() + ":" + port);
        System.out.println("Persistent chat data: " + java.nio.file.Path.of("data", "chat-data.txt").toAbsolutePath());
    }

    private void handlePage(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        byte[] body = WebClientPage.HTML.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String[] fields = readCredentials(exchange);
        if (fields == null) { respond(exchange, 400, "Send username and password."); return; }
        char[] password = fields[1].toCharArray();
        try {
            String token = store.register(fields[0], password);
            respond(exchange, 201, token);
            pushPresence();
        } catch (IllegalArgumentException invalid) { respond(exchange, 400, invalid.getMessage()); }
        catch (IOException failure) { respond(exchange, 500, "Could not save account data."); }
        finally { java.util.Arrays.fill(password, '\0'); }
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String[] fields = readCredentials(exchange);
        if (fields == null) { respond(exchange, 400, "Send username and password."); return; }
        char[] password = fields[1].toCharArray();
        String token = store.login(fields[0], password);
        java.util.Arrays.fill(password, '\0');
        if (token == null) { respond(exchange, 401, "Username or password is incorrect."); return; }
        respond(exchange, 200, token);
    }

    private void handleGroups(HttpExchange exchange) throws IOException {
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            respondJson(exchange, 200, jsonArray(store.groupsFor(username)));
        } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String name = readBody(exchange);
            try {
                String group = store.createGroup(username, name);
                respondJson(exchange, 201, "{\"name\":" + jsonString(group) + "}");
            } catch (IllegalArgumentException invalid) { respond(exchange, 400, invalid.getMessage()); }
            catch (IOException failure) { respond(exchange, 500, "Could not save group."); }
        } else respond(exchange, 405, "Method not allowed");
    }

    private void handleAvailableGroups(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        // Private groups are never listed to nonmembers.
        respondJson(exchange, 200, "[]");
    }

    private void handlePrivateGroupEndpoint(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        if (authenticatedUser(exchange) == null) { respond(exchange, 401, "Please sign in."); return; }
        respond(exchange, 403, "Groups are private. Ask the creator to add you.");
    }

    private void handleGroupMembers(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        String group = parseQuery(exchange.getRequestURI().getRawQuery()).get("group");
        ChatRepository.GroupDetails details = store.groupDetailsFor(username, group);
        if (details == null) { respond(exchange, 403, "This group is private."); return; }
        respondJson(exchange, 200, "{\"name\":" + jsonString(details.name()) + ",\"owner\":"
                + jsonString(details.owner()) + ",\"members\":" + jsonArray(details.members()) + "}");
    }

    private void handleAddGroupMember(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        String[] fields = readBody(exchange).split("\\n", 2);
        if (fields.length != 2 || fields[0].isBlank() || fields[1].isBlank()) { respond(exchange, 400, "Send group and username."); return; }
        try {
            boolean added = store.addGroupMember(username, fields[0].trim(), fields[1].trim());
            respondJson(exchange, 200, "{\"added\":" + added + "}");
        } catch (SecurityException denied) { respond(exchange, 403, denied.getMessage()); }
        catch (IllegalArgumentException invalid) { respond(exchange, 400, invalid.getMessage()); }
        catch (IOException failure) { respond(exchange, 500, "Could not save group membership."); }
    }

    private void handleRemoveGroupMember(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        String[] fields = readBody(exchange).split("\\n", 2);
        if (fields.length != 2 || fields[0].isBlank() || fields[1].isBlank()) { respond(exchange, 400, "Send group and username."); return; }
        String group = fields[0].trim(), member = fields[1].trim();
        try {
            boolean removed = store.removeGroupMember(username, group, member);
            if (removed) revokeGroupMember(group, member);
            respondJson(exchange, 200, "{\"removed\":" + removed + "}");
        } catch (SecurityException denied) { respond(exchange, 403, denied.getMessage()); }
        catch (IllegalArgumentException invalid) { respond(exchange, 400, invalid.getMessage()); }
        catch (IOException failure) { respond(exchange, 500, "Could not save group membership."); }
    }

    private void revokeGroupMember(String group, String username) {
        for (SseClient client : clients) {
            if (!client.username.equalsIgnoreCase(username) || !client.room.equalsIgnoreCase(group)) continue;
            if (clients.remove(client)) {
                try { client.send("access-revoked", jsonString(group)); } catch (IOException ignored) { }
                metrics.onDisconnect();
                try { client.out.close(); } catch (IOException ignored) { }
            }
        }
        pushMetrics(); pushPresence();
    }

    private void handleUsers(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in."); return; }
        respondJson(exchange, 200, jsonArray(store.registeredUsersExcept(username)));
    }

    private void handlePresence(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        if (authenticatedUser(exchange) == null) { respond(exchange, 401, "Please sign in."); return; }
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        respondJson(exchange, 200, presenceJson());
    }

    private String presenceJson() {
        List<String> people = store.registeredUsersExcept("");
        return "[" + String.join(",", people.stream().map(name -> {
            boolean online = clients.stream().anyMatch(client -> client.username.equalsIgnoreCase(name));
            return "{\"username\":" + jsonString(name) + ",\"online\":" + online + "}";
        }).toList()) + "]";
    }

    private void pushPresence() {
        String snapshot = presenceJson();
        for (SseClient client : clients) try { client.send("presence", snapshot); } catch (IOException ignored) { }
    }

    private void handleEvents(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
        String username = store.usernameForToken(query.get("token"));
        String room = query.getOrDefault("room", "General");
        if (username == null || !store.canAccessRoom(username, room)) { respond(exchange, 401, "Sign in and join this conversation."); return; }
        long lastSeenId = 0;
        try { lastSeenId = Math.max(0, Long.parseLong(query.getOrDefault("lastId", "0"))); }
        catch (NumberFormatException ignored) {}

        exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.getResponseHeaders().set("Connection", "keep-alive");
        exchange.sendResponseHeaders(200, 0);
        OutputStream os = exchange.getResponseBody();
        SseClient client = new SseClient(os, username, room);
        clients.add(client); metrics.onConnect(); pushMetrics(); pushPresence();
        try {
            for (Message msg : store.getMessagesAfter(lastSeenId, room))
                client.send("message", ProtocolCodec.encode(msg, msg.getProtocol()));
            while (true) { Thread.sleep(5000); client.send("ping", "ok"); }
        } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        catch (IOException disconnected) { /* Browser closed the stream. */ }
        finally {
            if (clients.remove(client)) { metrics.onDisconnect(); pushMetrics(); pushPresence(); }
            try { os.close(); } catch (IOException ignored) {}
        }
    }

    private void handleSend(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        String username = authenticatedUser(exchange);
        if (username == null) { respond(exchange, 401, "Please sign in again."); return; }
        String raw = readBody(exchange);
        Message incoming = ProtocolCodec.decode(raw);
        if (incoming == null || incoming.getContent() == null || incoming.getContent().isBlank()
                || incoming.getContent().length() > 4000) { respond(exchange, 400, "Invalid message."); return; }
        String room = incoming.getRoom() == null || incoming.getRoom().isBlank() ? "General" : incoming.getRoom();
        if (!store.canAccessRoom(username, room)) { respond(exchange, 403, "You cannot access this conversation."); return; }
        incoming.setSender(username);
        incoming.setRoom(room);
        Message saved;
        try { saved = store.saveForUser(username, incoming); }
        catch (SecurityException denied) { respond(exchange, 403, denied.getMessage()); return; }
        catch (IOException failure) {
            failure.printStackTrace(System.err);
            respond(exchange, 500, "Could not persist message.");
            return;
        }
        String wire = ProtocolCodec.encode(saved, saved.getProtocol());
        metrics.onMessage(saved.getProtocol(), wire.getBytes(StandardCharsets.UTF_8).length);
        boolean presenceChanged = false;
        for (SseClient client : clients) {
            if (!client.room.equalsIgnoreCase(room) || !store.canAccessRoom(client.username, room)) continue;
            try { client.send("message", wire); }
            catch (IOException dead) {
                if (clients.remove(client)) {
                    metrics.onDisconnect();
                    presenceChanged = true;
                    try { client.out.close(); } catch (IOException ignored) {}
                }
            }
        }
        pushMetrics();
        if (presenceChanged) pushPresence();
        byte[] response = wire.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "JSON".equals(saved.getProtocol())
                ? "application/json; charset=UTF-8" : "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(response); }
    }

    private void handleMetrics(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) { respond(exchange, 405, "Method not allowed"); return; }
        respondJson(exchange, 200, metrics.toJson(store.totalMessages()));
    }

    private String authenticatedUser(HttpExchange exchange) {
        String value = exchange.getRequestHeaders().getFirst("Authorization");
        if (value == null || !value.startsWith("Bearer ")) return null;
        return store.usernameForToken(value.substring(7).trim());
    }

    private String[] readCredentials(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        int split = body.indexOf('\n');
        if (split < 0) return null;
        return new String[]{body.substring(0, split).trim(), body.substring(split + 1)};
    }

    private String readBody(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (bytes.length > MAX_REQUEST_BYTES) throw new IOException("Request too large");
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private void pushMetrics() {
        String snapshot = metrics.toJson(store.totalMessages());
        for (SseClient client : clients) try { client.send("metrics", snapshot); } catch (IOException ignored) { }
    }

    private Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8), kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    private static String jsonArray(List<String> values) {
        return "[" + String.join(",", values.stream().map(ChatWebServer::jsonString).toList()) + "]";
    }
    private static String jsonString(String value) { return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
    private void respondJson(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }
    private void respond(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private String getLocalIp() {
        try {
            Enumeration<NetworkInterface> nets = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface net : Collections.list(nets)) {
                if (net.isLoopback() || !net.isUp()) continue;
                for (InetAddress addr : Collections.list(net.getInetAddresses()))
                    if (addr.getHostAddress().indexOf(':') == -1) return addr.getHostAddress();
            }
        } catch (Exception ignored) { }
        return "127.0.0.1";
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        new ChatWebServer(port).start();
    }
}
