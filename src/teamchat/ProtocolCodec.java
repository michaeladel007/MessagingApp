package teamchat;

import java.util.ArrayList;
import java.util.List;

/**
 * Encodes and decodes the two application-layer message formats used by the
 * chat.
 */
public final class ProtocolCodec {
    private ProtocolCodec() {
    }

    public static String normalizeProtocol(String protocol) {
        if (protocol == null || protocol.isBlank() || "CUSTOM".equalsIgnoreCase(protocol.trim()))
            return "CUSTOM";
        if ("JSON".equalsIgnoreCase(protocol.trim()))
            return "JSON";
        throw new IllegalArgumentException("Unsupported protocol: " + protocol);
    }

    public static String encode(Message msg, String protocol) {
        return "JSON".equals(normalizeProtocol(protocol)) ? encodeJson(msg) : encodeCustom(msg);
    }

    public static String encodeCustom(Message msg) {
        return "CUSTOM|" + msg.getId() + "|" + escapeCustom(msg.getSender()) + "|"
                + msg.getTimestamp() + "|" + escapeCustom(msg.getRoom()) + "|" + escapeCustom(msg.getContent());
    }

    public static String encodeJson(Message msg) {
        return "{\"id\":" + msg.getId() + ",\"sender\":\"" + escapeJson(msg.getSender())
                + "\",\"timestamp\":" + msg.getTimestamp() + ",\"content\":\""
                + escapeJson(msg.getContent()) + "\",\"room\":\"" + escapeJson(msg.getRoom()) + "\",\"protocol\":\""
                + normalizeProtocol(msg.getProtocol()) + "\"}";
    }

    public static Message decode(String raw) {
        if (raw == null || raw.isBlank())
            return null;
        // CUSTOM carries unquoted text after its last delimiter; preserve spaces at the
        // edges.
        String input = raw.startsWith("CUSTOM|") ? raw : raw.trim();
        try {
            if (input.startsWith("{"))
                return decodeJson(input);
            if (input.startsWith("CUSTOM|"))
                return decodeCustom(input);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        return null;
    }

    private static Message decodeCustom(String input) {
        List<String> fields = splitCustom(input);
        if (fields.size() != 6 || !"CUSTOM".equals(fields.get(0)))
            return null;
        long id = Long.parseLong(fields.get(1));
        long timestamp = Long.parseLong(fields.get(3));
        return new Message(id, fields.get(2), fields.get(5), "CUSTOM", timestamp, fields.get(4));
    }

    private static Message decodeJson(String json) {
        JsonReader reader = new JsonReader(json);
        Message message = reader.readMessage();
        if (!reader.atEnd())
            throw new IllegalArgumentException("Unexpected JSON data");
        return message;
    }

    private static String escapeCustom(String value) {
        if (value == null)
            return "";
        return value.replace("\\", "\\\\").replace("|", "\\|")
                .replace("\r", "\\r").replace("\n", "\\n");
    }

    private static List<String> splitCustom(String input) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (escaped) {
                if (c == 'n')
                    field.append('\n');
                else if (c == 'r')
                    field.append('\r');
                else
                    field.append(c);
                escaped = false;
            } else if (c == '\\')
                escaped = true;
            else if (c == '|' && fields.size() < 5) {
                fields.add(field.toString());
                field.setLength(0);
            } else
                field.append(c);
        }
        if (escaped)
            throw new IllegalArgumentException("Incomplete escape");
        fields.add(field.toString());
        return fields;
    }

    private static String escapeJson(String value) {
        if (value == null)
            return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20)
                        out.append(String.format("\\u%04x", (int) c));
                    else
                        out.append(c);
                }
            }
        }
        return out.toString();
    }

    /**
     * Small strict JSON reader for this project's flat message object; no external
     * library needed.
     */
    private static final class JsonReader {
        private final String text;
        private int pos;
        private long id = 0;
        private long timestamp = System.currentTimeMillis();
        private String sender;
        private String content;
        private String room = "General";
        private String protocol = "JSON";

        JsonReader(String text) {
            this.text = text;
        }

        Message readMessage() {
            skipSpace();
            expect('{');
            skipSpace();
            if (take('}'))
                throw new IllegalArgumentException("Empty object");
            while (true) {
                String key = readString();
                skipSpace();
                expect(':');
                skipSpace();
                switch (key) {
                    case "id" -> id = readLong();
                    case "timestamp" -> timestamp = readLong();
                    case "sender" -> sender = readString();
                    case "content" -> content = readString();
                    case "room" -> room = readString();
                    case "protocol" -> protocol = readString();
                    default -> skipValue();
                }
                skipSpace();
                if (take('}'))
                    break;
                expect(',');
                skipSpace();
            }
            if (sender == null || content == null)
                throw new IllegalArgumentException("Missing message fields");
            return new Message(id, sender, content, normalizeProtocol(protocol), timestamp, room);
        }

        boolean atEnd() {
            skipSpace();
            return pos == text.length();
        }

        private long readLong() {
            int start = pos;
            if (pos < text.length() && text.charAt(pos) == '-')
                pos++;
            while (pos < text.length() && Character.isDigit(text.charAt(pos)))
                pos++;
            if (start == pos || (pos == start + 1 && text.charAt(start) == '-'))
                throw new IllegalArgumentException("Expected integer");
            return Long.parseLong(text.substring(start, pos));
        }

        private String readString() {
            expect('"');
            StringBuilder out = new StringBuilder();
            while (pos < text.length()) {
                char c = text.charAt(pos++);
                if (c == '"')
                    return out.toString();
                if (c < 0x20)
                    throw new IllegalArgumentException("Control character in string");
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (pos >= text.length())
                    throw new IllegalArgumentException("Incomplete escape");
                char e = text.charAt(pos++);
                switch (e) {
                    case '"', '\\', '/' -> out.append(e);
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        if (pos + 4 > text.length())
                            throw new IllegalArgumentException("Bad unicode escape");
                        out.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> throw new IllegalArgumentException("Bad escape");
                }
            }
            throw new IllegalArgumentException("Unclosed string");
        }

        private void skipValue() {
            if (pos >= text.length())
                throw new IllegalArgumentException("Missing value");
            if (text.charAt(pos) == '"') {
                readString();
                return;
            }
            while (pos < text.length() && text.charAt(pos) != ',' && text.charAt(pos) != '}')
                pos++;
        }

        private void skipSpace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos)))
                pos++;
        }

        private boolean take(char c) {
            if (pos < text.length() && text.charAt(pos) == c) {
                pos++;
                return true;
            }
            return false;
        }

        private void expect(char c) {
            if (!take(c))
                throw new IllegalArgumentException("Expected " + c);
        }
    }
}
