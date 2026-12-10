package teamchat;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/** Persistent accounts, memberships, and chat history for this local class project. */
public final class ChatRepository {
    // Synchronized operations protect shared state and serialize writes to the data file.
    private static final int PASSWORD_ITERATIONS = 120_000;
    private static final int PASSWORD_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path file;
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Group> groups = new HashMap<>();
    private final Map<String, String> sessions = new HashMap<>(); // Sessions stay in memory; users sign in again after a restart.
    private final List<Message> messages = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong();

    public ChatRepository() throws IOException { this(Path.of("data", "chat-data.txt")); }

    public ChatRepository(Path file) throws IOException {
        this.file = file.toAbsolutePath();
        load();
        groups.putIfAbsent(key("General"), new Group("General", "system", false));
        persist();
    }

    public synchronized String register(String username, char[] password) throws IOException {
        String display = validateUsername(username);
        String userKey = key(display);
        if (users.containsKey(userKey)) throw new IllegalArgumentException("That username is already registered.");
        if (password == null || password.length < 8 || password.length > 128)
            throw new IllegalArgumentException("Password must be 8 to 128 characters.");
        byte[] salt = new byte[16]; RANDOM.nextBytes(salt);
        users.put(userKey, new User(display, salt, hash(password, salt)));
        groups.computeIfAbsent(key("General"), ignored -> new Group("General", "system", false)).members.add(userKey);
        persist();
        return createSession(userKey);
    }

    public synchronized String login(String username, char[] password) {
        if (username == null || password == null) return null;
        User user = users.get(key(username.trim()));
        if (user == null) return null;
        byte[] candidate;
        try { candidate = hash(password, user.salt); }
        catch (IllegalStateException e) { return null; }
        if (!MessageDigest.isEqual(candidate, user.passwordHash)) return null; // Use a timing-resistant hash comparison.
        return createSession(key(user.username));
    }

    public synchronized String usernameForToken(String token) {
        String userKey = sessions.get(token);
        User user = userKey == null ? null : users.get(userKey);
        return user == null ? null : user.username;
    }

    public synchronized boolean isMember(String username, String groupName) {
        Group group = groups.get(key(groupName));
        return group != null && group.members.contains(key(username));
    }

    // Groups require membership; direct rooms allow only their two registered participants.
    public synchronized boolean canAccessRoom(String username, String room) {
        if (room == null || !room.startsWith("DM|")) return isMember(username, room);
        String[] parts = room.split("\\|", -1);
        if (parts.length != 3 || parts[1].equals(parts[2])) return false;
        String userKey = key(username);
        return (userKey.equals(parts[1]) || userKey.equals(parts[2]))
                && users.containsKey(parts[1]) && users.containsKey(parts[2]);
    }

    public synchronized List<String> registeredUsersExcept(String username) {
        String excluded = key(username);
        List<String> names = new ArrayList<>();
        for (User user : users.values()) if (!key(user.username).equals(excluded)) names.add(user.username);
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static String directRoom(String first, String second) {
        String a = key(first), b = key(second);
        if (a.isEmpty() || b.isEmpty() || a.equals(b)) throw new IllegalArgumentException("Choose another user.");
        List<String> pair = new ArrayList<>(List.of(a, b));
        pair.sort(String::compareTo); // Both participants derive the same room key regardless of argument order.
        return "DM|" + pair.get(0) + "|" + pair.get(1);
    }

    public synchronized List<String> groupsFor(String username) {
        List<String> names = new ArrayList<>();
        for (Group group : groups.values()) if (group.members.contains(key(username))) names.add(group.name);
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public synchronized GroupDetails groupDetailsFor(String username, String groupName) {
        Group group = groups.get(key(groupName));
        if (group == null || !group.members.contains(key(username))) return null;
        User owner = users.get(group.owner);
        List<String> memberNames = group.members.stream()
                .map(users::get).filter(java.util.Objects::nonNull).map(User::username)
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
        return new GroupDetails(group.name, owner == null ? group.owner : owner.username, memberNames);
    }

    public synchronized boolean addGroupMember(String actor, String groupName, String memberName) throws IOException {
        Group group = requireGroupOwner(actor, groupName);
        User member = users.get(key(memberName));
        if (member == null) throw new IllegalArgumentException("That account does not exist.");
        boolean changed = group.members.add(key(member.username));
        if (changed) {
            try { persist(); }
            catch (IOException failure) { group.members.remove(key(member.username)); throw failure; } // Undo the addition if saving fails.
        }
        return changed;
    }

    public synchronized boolean removeGroupMember(String actor, String groupName, String memberName) throws IOException {
        Group group = requireGroupOwner(actor, groupName);
        String memberKey = key(memberName);
        if (memberKey.equals(group.owner)) throw new IllegalArgumentException("The group owner cannot remove themselves.");
        boolean changed = group.members.remove(memberKey);
        if (changed) {
            try { persist(); }
            catch (IOException failure) { group.members.add(memberKey); throw failure; }
        }
        return changed;
    }

    private Group requireGroupOwner(String actor, String groupName) {
        Group group = groups.get(key(groupName));
        if (group == null) throw new IllegalArgumentException("Group not found.");
        if (!group.owner.equals(key(actor))) throw new SecurityException("Only the group creator can manage members.");
        return group;
    }

    public synchronized String createGroup(String username, String groupName) throws IOException {
        String name = validateGroupName(groupName);
        String groupKey = key(name);
        if (groups.containsKey(groupKey)) throw new IllegalArgumentException("A group with that name already exists.");
        Group group = new Group(name, key(username), false);
        groups.put(groupKey, group);
        group.members.add(key(username));
        persist();
        return group.name;
    }

    public synchronized Message save(Message incoming) throws IOException {
        long id = ids.incrementAndGet(); // IDs span all rooms and continue above the maximum restored by load().
        Message saved = new Message(id, incoming.getSender(), incoming.getContent(),
                ProtocolCodec.normalizeProtocol(incoming.getProtocol()),
                incoming.getTimestamp() == 0 ? System.currentTimeMillis() : incoming.getTimestamp(), incoming.getRoom());
        messages.add(saved);
        persist(); // Finish persistence before the caller acknowledges or broadcasts the message.
        return saved;
    }

    // Keep the access check and save under the same lock to prevent membership-change races.
    public synchronized Message saveForUser(String username, Message incoming) throws IOException {
        if (!canAccessRoom(username, incoming.getRoom())) throw new SecurityException("You cannot access this conversation.");
        return save(incoming);
    }

    // Reconnect replay: return only newer messages from the requested room.
    public synchronized List<Message> getMessagesAfter(long lastSeenId, String groupName) {
        List<Message> result = new ArrayList<>();
        for (Message message : messages)
            if (message.getId() > lastSeenId && key(message.getRoom()).equals(key(groupName))) result.add(message);
        return result;
    }

    public synchronized int totalMessages() { return messages.size(); }

    private String createSession(String userKey) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userKey);
        return token;
    }

    private void load() throws IOException {
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] f = line.split("\\|", -1);
            try {
                // Record types: U=user, G/G2=group, J=membership, M=message; G marks legacy groups.
                switch (f[0]) {
                    case "U" -> users.put(f[1], new User(dec(f[2]), Base64.getDecoder().decode(f[3]), Base64.getDecoder().decode(f[4])));
                    case "G" -> groups.put(f[1], new Group(dec(f[2]), f[3], true));
                    case "G2" -> groups.put(f[1], new Group(dec(f[2]), f[3], false));
                    case "J" -> { Group g = groups.get(f[1]); if (g != null) g.members.add(f[2]); }
                    case "M" -> {
                        Message m = new Message(Long.parseLong(f[1]), dec(f[5]), dec(f[6]), f[3], Long.parseLong(f[2]), dec(f[4]));
                        messages.add(m); ids.accumulateAndGet(m.getId(), Math::max);
                    }
                    default -> { }
                }
            } catch (RuntimeException malformedLine) {
                throw new IOException("Invalid chat data record in " + file, malformedLine);
            }
        }
        // Migrate legacy non-General groups to creator-only membership without deleting history.
        for (Group group : groups.values()) {
            if (!group.legacy) continue;
            if (!key(group.name).equals(key("General"))) {
                group.members.clear();
                if (users.containsKey(group.owner)) group.members.add(group.owner);
            }
            group.legacy = false;
        }
    }

    private void persist() throws IOException {
        Files.createDirectories(file.getParent());
        List<String> lines = new ArrayList<>();
        users.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            User u = entry.getValue();
            lines.add("U|" + entry.getKey() + "|" + enc(u.username) + "|" + Base64.getEncoder().encodeToString(u.salt)
                    + "|" + Base64.getEncoder().encodeToString(u.passwordHash));
        });
        groups.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            Group g = entry.getValue();
            lines.add("G2|" + entry.getKey() + "|" + enc(g.name) + "|" + g.owner);
            g.members.stream().sorted().forEach(member -> lines.add("J|" + entry.getKey() + "|" + member));
        });
        for (Message m : messages) lines.add("M|" + m.getId() + "|" + m.getTimestamp() + "|" + m.getProtocol()
                + "|" + enc(m.getRoom()) + "|" + enc(m.getSender()) + "|" + enc(m.getContent()));
        // Write a complete snapshot first, then replace the live file atomically where supported.
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        moveIntoPlaceWithRetry(temp);
    }

    private void moveIntoPlaceWithRetry(Path temp) throws IOException {
        for (int attempt = 0; ; attempt++) {
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                return;
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (AccessDeniedException temporarilyLocked) {
                // Windows tools can briefly lock the data file; use short, bounded retries.
                if (attempt >= 4) throw temporarilyLocked;
                try { Thread.sleep(20L * (attempt + 1)); }
                catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted while saving chat data", interrupted);
                }
            }
        }
    }

    private static String validateUsername(String value) {
        if (value == null) throw new IllegalArgumentException("Enter a username.");
        String name = value.trim();
        if (!name.matches("[A-Za-z0-9_.-]{3,24}"))
            throw new IllegalArgumentException("Username must be 3 to 24 characters: letters, numbers, dot, underscore, or hyphen.");
        return name;
    }

    private static String validateGroupName(String value) {
        if (value == null) throw new IllegalArgumentException("Enter a group name.");
        String name = value.trim();
        if (!name.matches("[A-Za-z0-9 _.-]{1,32}"))
            throw new IllegalArgumentException("Group names may use letters, numbers, spaces, dot, underscore, and hyphen (up to 32 characters).");
        return name;
    }

    // PBKDF2 derives a salted password hash; repeated iterations make password guesses more expensive.
    private static byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PASSWORD_ITERATIONS, PASSWORD_BITS);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (Exception e) { throw new IllegalStateException("Password hashing is unavailable", e); }
        finally { spec.clearPassword(); }
    }

    // Normalize lookup keys consistently, independent of the machine's locale.
    private static String key(String value) { return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT); }
    // Base64 keeps delimiters and newlines out of stored fields; it does not encrypt them.
    private static String enc(String value) { return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)); }
    private static String dec(String value) { return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); }

    private record User(String username, byte[] salt, byte[] passwordHash) {}
    public record GroupDetails(String name, String owner, List<String> members) {}
    private static final class Group {
        final String name; final String owner; final Set<String> members = new LinkedHashSet<>();
        boolean legacy;
        Group(String name, String owner, boolean legacy) { this.name = name; this.owner = owner; this.legacy = legacy; }
    }
}
